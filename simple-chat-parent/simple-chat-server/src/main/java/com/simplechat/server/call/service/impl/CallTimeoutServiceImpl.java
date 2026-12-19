package com.simplechat.server.call.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.simplechat.server.call.config.CallProperties;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.CallLockService;
import com.simplechat.server.call.service.CallTimeoutService;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 定时扫描：响铃超时置 TIMEOUT，超长通话置 ENDED，并释放用户锁、推送事件。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CallTimeoutServiceImpl implements CallTimeoutService {

    private static final int SWEEP_BATCH_SIZE = 100;

    private final CallMapper callMapper;
    private final CallProperties callProperties;
    private final CallLockService callLockService;
    private final WsEventPublisher wsEventPublisher;

    @Override
    @Scheduled(fixedDelayString = "${simple-chat.call.sweep-interval-ms:1000}")
    public void sweep() {
        sweepRingingTimeout();
        sweepActiveOvertime();
    }

    private void sweepRingingTimeout() {
        LocalDateTime deadline = LocalDateTime.now()
                .minusSeconds(callProperties.getRingTimeoutSeconds());
        List<Call> expired = callMapper.selectList(Wrappers.<Call>lambdaQuery()
                .eq(Call::getStatus, CallStatus.RINGING.getCode())
                .le(Call::getCreateTime, deadline)
                .orderByAsc(Call::getId)
                .last("LIMIT " + SWEEP_BATCH_SIZE));
        for (Call call : expired) {
            boolean updated = transitionToTerminal(call, CallStatus.RINGING, CallStatus.TIMEOUT);
            if (!updated) {
                continue;
            }
            releaseAndNotifyBoth(call, WsProtocol.TYPE_CALL_TIMEOUT);
            log.info("通话响铃超时: callId={}, callerId={}, calleeId={}",
                    call.getId(), call.getCallerId(), call.getCalleeId());
        }
    }

    private void sweepActiveOvertime() {
        LocalDateTime deadline = LocalDateTime.now()
                .minusSeconds(callProperties.getMaxCallSeconds());
        List<Call> overtime = callMapper.selectList(Wrappers.<Call>lambdaQuery()
                .eq(Call::getStatus, CallStatus.ACTIVE.getCode())
                .le(Call::getAcceptTime, deadline)
                .orderByAsc(Call::getId)
                .last("LIMIT " + SWEEP_BATCH_SIZE));
        for (Call call : overtime) {
            boolean updated = transitionToTerminal(call, CallStatus.ACTIVE, CallStatus.ENDED);
            if (!updated) {
                continue;
            }
            releaseAndNotifyBoth(call, WsProtocol.TYPE_CALL_ENDED);
            log.warn("通话超过最长时长被强制结束: callId={}, callerId={}, calleeId={}",
                    call.getId(), call.getCallerId(), call.getCalleeId());
        }
    }

    private boolean transitionToTerminal(Call call, CallStatus from, CallStatus to) {
        LocalDateTime now = LocalDateTime.now();
        int rows = callMapper.update(null, Wrappers.<Call>lambdaUpdate()
                .eq(Call::getId, call.getId())
                .eq(Call::getStatus, from.getCode())
                .set(Call::getStatus, to.getCode())
                .set(Call::getEndTime, now)
                .set(Call::getUpdateTime, now));
        return rows > 0;
    }

    private void releaseAndNotifyBoth(Call call, String eventType) {
        unlockQuietly(call.getCallerId(), call.getId());
        unlockQuietly(call.getCalleeId(), call.getId());
        Map<String, Object> payload = Map.of("callId", call.getId());
        wsEventPublisher.publishCallEvent(call.getCallerId(), eventType, payload);
        wsEventPublisher.publishCallEvent(call.getCalleeId(), eventType, payload);
    }

    private void unlockQuietly(Long userId, Long callId) {
        try {
            callLockService.unlock(userId, callId);
        } catch (RuntimeException e) {
            log.warn("超时清理释放通话锁失败，等待 TTL 兜底: userId={}, callId={}", userId, callId, e);
        }
    }
}
