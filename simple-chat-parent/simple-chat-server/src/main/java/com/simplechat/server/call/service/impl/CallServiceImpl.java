package com.simplechat.server.call.service.impl;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.common.util.BeanUtils;
import com.simplechat.server.call.config.CallProperties;
import com.simplechat.server.call.dto.StartCallRequest;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.CallLockService;
import com.simplechat.server.call.service.CallService;
import com.simplechat.server.call.vo.CallVO;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.mapper.ConversationMapper;
import com.simplechat.server.friend.service.FriendService;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一对一视频通话服务实现：状态 CAS + 用户锁 + 事件推送。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CallServiceImpl implements CallService {

    private static final int CONVERSATION_TYPE_SINGLE = 1;
    private static final String ROOM_NAME_PREFIX = "call_";
    private static final long MILLIS_PER_SECOND = 1000L;

    private final CallMapper callMapper;
    private final ConversationMapper conversationMapper;
    private final FriendService friendService;
    private final UserService userService;
    private final CallLockService callLockService;
    private final WsEventPublisher wsEventPublisher;
    private final CallProperties callProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CallVO startCall(Long callerId, StartCallRequest request) {
        Conversation conversation = conversationMapper.selectById(request.getConversationId());
        if (conversation == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        if (conversation.getType() == null || conversation.getType() != CONVERSATION_TYPE_SINGLE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "仅支持单聊会话发起视频通话");
        }
        Long calleeId = resolveCallee(callerId, conversation);
        if (callerId.equals(calleeId) || !friendService.areFriends(callerId, calleeId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能呼叫好友");
        }

        Call call = new Call();
        call.setId(IdWorker.getId());
        call.setRoomName(ROOM_NAME_PREFIX + call.getId());
        call.setConversationId(conversation.getId());
        call.setCallerId(callerId);
        call.setCalleeId(calleeId);
        call.setStatus(CallStatus.RINGING.getCode());
        LocalDateTime now = LocalDateTime.now();
        call.setCreateTime(now);
        call.setUpdateTime(now);
        if (!callLockService.tryLock(callerId, call.getId())) {
            throw new BizException(ErrorCode.CALL_BUSY, "您正在通话中");
        }
        boolean calleeLocked;
        try {
            calleeLocked = callLockService.tryLock(calleeId, call.getId());
        } catch (RuntimeException e) {
            unlockQuietly(callerId, call.getId());
            throw e;
        }
        if (!calleeLocked) {
            unlockQuietly(callerId, call.getId());
            throw new BizException(ErrorCode.CALL_BUSY, "对方正在通话中");
        }
        registerUnlockOnRollback(callerId, calleeId, call.getId());
        callMapper.insert(call);

        UserVO caller = userService.getProfile(callerId);
        long expireAt = System.currentTimeMillis()
                + callProperties.getRingTimeoutSeconds() * MILLIS_PER_SECOND;
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("callId", call.getId());
        payload.put("conversationId", conversation.getId());
        payload.put("callerId", callerId);
        payload.put("callerName", caller == null ? null : caller.getNickname());
        payload.put("callerAvatarFileId", caller == null ? null : caller.getAvatarFileId());
        payload.put("expireAt", expireAt);
        wsEventPublisher.publishCallEvent(calleeId, WsProtocol.TYPE_CALL_INVITE, payload);
        log.info("发起视频通话: callId={}, callerId={}, calleeId={}",
                call.getId(), callerId, calleeId);
        return toVO(call);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CallVO accept(Long userId, Long callId) {
        Call call = requireCall(callId);
        if (!call.getCalleeId().equals(userId)) {
            throw new BizException(ErrorCode.CALL_FORBIDDEN);
        }
        LocalDateTime now = LocalDateTime.now();
        int rows = callMapper.update(null, Wrappers.<Call>lambdaUpdate()
                .eq(Call::getId, callId)
                .eq(Call::getStatus, CallStatus.RINGING.getCode())
                .set(Call::getStatus, CallStatus.ACTIVE.getCode())
                .set(Call::getAcceptTime, now)
                .set(Call::getUpdateTime, now));
        if (rows == 0) {
            throw new BizException(ErrorCode.CALL_STATE_INVALID);
        }
        afterCommit(() -> renewActiveQuietly(call));
        wsEventPublisher.publishCallEvent(call.getCallerId(),
                WsProtocol.TYPE_CALL_ACCEPTED, Map.of("callId", callId));
        call.setStatus(CallStatus.ACTIVE.getCode());
        call.setAcceptTime(now);
        call.setUpdateTime(now);
        return toVO(call);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CallVO reject(Long userId, Long callId) {
        Call call = requireCall(callId);
        if (!call.getCalleeId().equals(userId)) {
            throw new BizException(ErrorCode.CALL_FORBIDDEN);
        }
        return finishRinging(call, CallStatus.REJECTED,
                WsProtocol.TYPE_CALL_REJECTED, call.getCallerId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CallVO cancel(Long userId, Long callId) {
        Call call = requireCall(callId);
        if (!call.getCallerId().equals(userId)) {
            throw new BizException(ErrorCode.CALL_FORBIDDEN);
        }
        return finishRinging(call, CallStatus.CANCELED,
                WsProtocol.TYPE_CALL_CANCELED, call.getCalleeId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CallVO end(Long userId, Long callId) {
        Call call = requireCall(callId);
        Long peerId = resolvePeer(call, userId);
        LocalDateTime now = LocalDateTime.now();
        int rows = callMapper.update(null, Wrappers.<Call>lambdaUpdate()
                .eq(Call::getId, callId)
                .eq(Call::getStatus, CallStatus.ACTIVE.getCode())
                .set(Call::getStatus, CallStatus.ENDED.getCode())
                .set(Call::getEndTime, now)
                .set(Call::getUpdateTime, now));
        if (rows == 0) {
            throw new BizException(ErrorCode.CALL_STATE_INVALID);
        }
        afterCommit(() -> releaseLocksQuietly(call));
        wsEventPublisher.publishCallEvent(peerId,
                WsProtocol.TYPE_CALL_ENDED, Map.of("callId", callId));
        call.setStatus(CallStatus.ENDED.getCode());
        call.setEndTime(now);
        call.setUpdateTime(now);
        return toVO(call);
    }

    @Override
    public CallVO getCall(Long userId, Long callId) {
        Call call = requireCall(callId);
        resolvePeer(call, userId);
        return toVO(call);
    }

    private CallVO finishRinging(Call call, CallStatus targetStatus, String notifyType, Long notifyUserId) {
        LocalDateTime now = LocalDateTime.now();
        int rows = callMapper.update(null, Wrappers.<Call>lambdaUpdate()
                .eq(Call::getId, call.getId())
                .eq(Call::getStatus, CallStatus.RINGING.getCode())
                .set(Call::getStatus, targetStatus.getCode())
                .set(Call::getEndTime, now)
                .set(Call::getUpdateTime, now));
        if (rows == 0) {
            throw new BizException(ErrorCode.CALL_STATE_INVALID);
        }
        afterCommit(() -> releaseLocksQuietly(call));
        wsEventPublisher.publishCallEvent(notifyUserId, notifyType, Map.of("callId", call.getId()));
        call.setStatus(targetStatus.getCode());
        call.setEndTime(now);
        call.setUpdateTime(now);
        return toVO(call);
    }

    private void registerUnlockOnRollback(Long callerId, Long calleeId, Long callId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    unlockQuietly(callerId, callId);
                    unlockQuietly(calleeId, callId);
                }
            }
        });
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
            return;
        }
        action.run();
    }

    private void renewActiveQuietly(Call call) {
        renewActiveQuietly(call.getCallerId(), call.getId());
        renewActiveQuietly(call.getCalleeId(), call.getId());
    }

    private void renewActiveQuietly(Long userId, Long callId) {
        try {
            callLockService.markActive(userId, callId);
        } catch (RuntimeException e) {
            log.warn("延长通话锁失败: userId={}, callId={}", userId, callId, e);
        }
    }

    private void releaseLocksQuietly(Call call) {
        unlockQuietly(call.getCallerId(), call.getId());
        unlockQuietly(call.getCalleeId(), call.getId());
    }

    private void unlockQuietly(Long userId, Long callId) {
        try {
            callLockService.unlock(userId, callId);
        } catch (RuntimeException e) {
            log.warn("释放通话锁失败，等待 TTL 兜底: userId={}, callId={}", userId, callId, e);
        }
    }

    private Long resolveCallee(Long callerId, Conversation conversation) {
        if (callerId.equals(conversation.getUser1Id())) {
            return conversation.getUser2Id();
        }
        if (callerId.equals(conversation.getUser2Id())) {
            return conversation.getUser1Id();
        }
        throw new BizException(ErrorCode.CALL_FORBIDDEN, "非会话成员");
    }

    private Long resolvePeer(Call call, Long userId) {
        if (call.getCallerId().equals(userId)) {
            return call.getCalleeId();
        }
        if (call.getCalleeId().equals(userId)) {
            return call.getCallerId();
        }
        throw new BizException(ErrorCode.CALL_FORBIDDEN);
    }

    private Call requireCall(Long callId) {
        Call call = callMapper.selectById(callId);
        if (call == null) {
            throw new BizException(ErrorCode.CALL_NOT_FOUND);
        }
        return call;
    }

    private CallVO toVO(Call call) {
        return BeanUtils.toBean(call, CallVO.class);
    }
}
