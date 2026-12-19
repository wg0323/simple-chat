package com.simplechat.server.call.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.call.config.CallProperties;
import com.simplechat.server.call.dto.StartCallRequest;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.impl.CallServiceImpl;
import com.simplechat.server.call.vo.CallVO;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.mapper.ConversationMapper;
import com.simplechat.server.friend.service.FriendService;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 视频通话服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class CallServiceTest {

    private static final Long CALLER_ID = 1001L;
    private static final Long CALLEE_ID = 1002L;
    private static final Long CONVERSATION_ID = 2001L;
    private static final Long CALL_ID = 9001L;

    @Mock
    private CallMapper callMapper;

    @Mock
    private ConversationMapper conversationMapper;

    @Mock
    private FriendService friendService;

    @Mock
    private UserService userService;

    @Mock
    private CallLockService callLockService;

    @Mock
    private WsEventPublisher wsEventPublisher;

    private CallServiceImpl callService;

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""), Call.class);
    }

    @BeforeEach
    void setUp() {
        CallProperties properties = new CallProperties();
        properties.setRingTimeoutSeconds(30);
        properties.setLockTtlSeconds(60);
        properties.setActiveLockTtlSeconds(14400);
        properties.setMaxCallSeconds(14400);
        callService = new CallServiceImpl(
                callMapper, conversationMapper, friendService, userService,
                callLockService, wsEventPublisher, properties);
    }

    @Test
    void should_createRingingCallAndNotifyCallee_when_startCallWithFriend() {
        when(conversationMapper.selectById(CONVERSATION_ID)).thenReturn(singleConversation());
        when(friendService.areFriends(CALLER_ID, CALLEE_ID)).thenReturn(true);
        when(callLockService.tryLock(eq(CALLER_ID), anyLong())).thenReturn(true);
        when(callLockService.tryLock(eq(CALLEE_ID), anyLong())).thenReturn(true);
        when(userService.getProfile(CALLER_ID)).thenReturn(callerProfile());

        CallVO result = callService.startCall(CALLER_ID, startRequest());

        Long callId = result.getId();
        assertNotNull(callId);
        assertEquals(CallStatus.RINGING.getCode(), result.getStatus());
        assertEquals(CALLEE_ID, result.getCalleeId());
        ArgumentCaptor<Call> callCaptor = ArgumentCaptor.forClass(Call.class);
        verify(callMapper).insert(callCaptor.capture());
        assertEquals("call_" + callId, callCaptor.getValue().getRoomName());
        verify(callLockService).tryLock(CALLER_ID, callId);
        verify(callLockService).tryLock(CALLEE_ID, callId);

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLEE_ID), eq(WsProtocol.TYPE_CALL_INVITE), payloadCaptor.capture());
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) payloadCaptor.getValue();
        assertEquals(callId, payload.get("callId"));
        assertEquals(CONVERSATION_ID, payload.get("conversationId"));
        assertEquals("小明", payload.get("callerName"));
        assertNotNull(payload.get("expireAt"));
        assertTrue((Long) payload.get("expireAt") > System.currentTimeMillis());
    }

    @Test
    void should_throwForbidden_when_callerIsNotFriend() {
        when(conversationMapper.selectById(CONVERSATION_ID)).thenReturn(singleConversation());
        when(friendService.areFriends(CALLER_ID, CALLEE_ID)).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> callService.startCall(CALLER_ID, startRequest()));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        verify(callLockService, never()).tryLock(any(), any());
        verify(callMapper, never()).insert(any(Call.class));
        verify(wsEventPublisher, never()).publishCallEvent(any(), any(), any());
    }

    @Test
    void should_releaseCallerLockAndThrowBusy_when_calleeAlreadyLocked() {
        when(conversationMapper.selectById(CONVERSATION_ID)).thenReturn(singleConversation());
        when(friendService.areFriends(CALLER_ID, CALLEE_ID)).thenReturn(true);
        when(callLockService.tryLock(eq(CALLER_ID), anyLong())).thenReturn(true);
        when(callLockService.tryLock(eq(CALLEE_ID), anyLong())).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> callService.startCall(CALLER_ID, startRequest()));

        assertEquals(ErrorCode.CALL_BUSY, exception.getErrorCode());
        assertEquals("对方正在通话中", exception.getMessage());
        verify(callLockService).unlock(eq(CALLER_ID), anyLong());
        verify(callMapper, never()).insert(any(Call.class));
        verify(wsEventPublisher, never()).publishCallEvent(any(), any(), any());
    }

    @Test
    void should_transitionToActiveAndNotifyCaller_when_calleeAccepts() {
        Call call = ringingCall();
        when(callMapper.selectById(CALL_ID)).thenReturn(call);
        when(callMapper.update(isNull(), any())).thenReturn(1);

        CallVO result = callService.accept(CALLEE_ID, CALL_ID);

        assertEquals(CallStatus.ACTIVE.getCode(), result.getStatus());
        assertNotNull(result.getAcceptTime());
        verify(callLockService).markActive(CALLER_ID, CALL_ID);
        verify(callLockService).markActive(CALLEE_ID, CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLER_ID), eq(WsProtocol.TYPE_CALL_ACCEPTED), eq(Map.of("callId", CALL_ID)));
    }

    @Test
    void should_throwStateInvalid_when_acceptOnTerminalCall() {
        when(callMapper.selectById(CALL_ID)).thenReturn(ringingCall());
        when(callMapper.update(isNull(), any())).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> callService.accept(CALLEE_ID, CALL_ID));

        assertEquals(ErrorCode.CALL_STATE_INVALID, exception.getErrorCode());
        verify(callLockService, never()).markActive(any(), any());
        verify(wsEventPublisher, never()).publishCallEvent(any(), any(), any());
    }

    @Test
    void should_throwForbidden_when_callerTriesToAccept() {
        when(callMapper.selectById(CALL_ID)).thenReturn(ringingCall());

        BizException exception = assertThrows(BizException.class,
                () -> callService.accept(CALLER_ID, CALL_ID));

        assertEquals(ErrorCode.CALL_FORBIDDEN, exception.getErrorCode());
        verify(callMapper, never()).update(any(), any());
    }

    @Test
    void should_rejectAndNotifyCaller_when_calleeRejects() {
        when(callMapper.selectById(CALL_ID)).thenReturn(ringingCall());
        when(callMapper.update(isNull(), any())).thenReturn(1);

        CallVO result = callService.reject(CALLEE_ID, CALL_ID);

        assertEquals(CallStatus.REJECTED.getCode(), result.getStatus());
        verify(callLockService).unlock(CALLER_ID, CALL_ID);
        verify(callLockService).unlock(CALLEE_ID, CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLER_ID), eq(WsProtocol.TYPE_CALL_REJECTED), eq(Map.of("callId", CALL_ID)));
    }

    @Test
    void should_cancelAndNotifyCallee_when_callerCancels() {
        when(callMapper.selectById(CALL_ID)).thenReturn(ringingCall());
        when(callMapper.update(isNull(), any())).thenReturn(1);

        CallVO result = callService.cancel(CALLER_ID, CALL_ID);

        assertEquals(CallStatus.CANCELED.getCode(), result.getStatus());
        verify(callLockService).unlock(CALLER_ID, CALL_ID);
        verify(callLockService).unlock(CALLEE_ID, CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLEE_ID), eq(WsProtocol.TYPE_CALL_CANCELED), eq(Map.of("callId", CALL_ID)));
    }

    @Test
    void should_endAndNotifyPeer_when_activeCallEnds() {
        when(callMapper.selectById(CALL_ID)).thenReturn(activeCall());
        when(callMapper.update(isNull(), any())).thenReturn(1);

        CallVO result = callService.end(CALLEE_ID, CALL_ID);

        assertEquals(CallStatus.ENDED.getCode(), result.getStatus());
        assertNotNull(result.getEndTime());
        verify(callLockService).unlock(CALLER_ID, CALL_ID);
        verify(callLockService).unlock(CALLEE_ID, CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLER_ID), eq(WsProtocol.TYPE_CALL_ENDED), eq(Map.of("callId", CALL_ID)));
    }

    @Test
    void should_throwForbidden_when_getCallByNonParticipant() {
        when(callMapper.selectById(CALL_ID)).thenReturn(activeCall());

        BizException exception = assertThrows(BizException.class,
                () -> callService.getCall(3003L, CALL_ID));

        assertEquals(ErrorCode.CALL_FORBIDDEN, exception.getErrorCode());
    }

    private StartCallRequest startRequest() {
        StartCallRequest request = new StartCallRequest();
        request.setConversationId(CONVERSATION_ID);
        return request;
    }

    private Conversation singleConversation() {
        Conversation conversation = new Conversation();
        conversation.setId(CONVERSATION_ID);
        conversation.setType(1);
        conversation.setUser1Id(CALLER_ID);
        conversation.setUser2Id(CALLEE_ID);
        return conversation;
    }

    private UserVO callerProfile() {
        UserVO user = new UserVO();
        user.setId(CALLER_ID);
        user.setNickname("小明");
        user.setAvatarFileId(8001L);
        return user;
    }

    private Call ringingCall() {
        Call call = new Call();
        call.setId(CALL_ID);
        call.setRoomName("call_" + CALL_ID);
        call.setConversationId(CONVERSATION_ID);
        call.setCallerId(CALLER_ID);
        call.setCalleeId(CALLEE_ID);
        call.setStatus(CallStatus.RINGING.getCode());
        return call;
    }

    private Call activeCall() {
        Call call = ringingCall();
        call.setStatus(CallStatus.ACTIVE.getCode());
        return call;
    }
}
