package com.simplechat.server.call.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.simplechat.server.call.config.CallProperties;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.impl.CallTimeoutServiceImpl;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通话超时与滞留清理单元测试。
 */
@ExtendWith(MockitoExtension.class)
class CallTimeoutServiceTest {

    private static final Long CALL_ID = 9001L;
    private static final Long CALLER_ID = 1001L;
    private static final Long CALLEE_ID = 1002L;

    @Mock
    private CallMapper callMapper;

    @Mock
    private CallLockService callLockService;

    @Mock
    private WsEventPublisher wsEventPublisher;

    private CallTimeoutServiceImpl timeoutService;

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
        timeoutService = new CallTimeoutServiceImpl(
                callMapper, properties, callLockService, wsEventPublisher);
    }

    @Test
    void should_markTimeoutAndNotifyBoth_when_ringingExpired() {
        when(callMapper.selectList(any())).thenReturn(List.of(call(CallStatus.RINGING)), List.of());
        when(callMapper.update(isNull(), any())).thenReturn(1);

        timeoutService.sweep();

        verify(callLockService).unlock(CALLER_ID, CALL_ID);
        verify(callLockService).unlock(CALLEE_ID, CALL_ID);
        Map<String, Object> payload = Map.of("callId", CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLER_ID), eq(WsProtocol.TYPE_CALL_TIMEOUT), eq(payload));
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLEE_ID), eq(WsProtocol.TYPE_CALL_TIMEOUT), eq(payload));
    }

    @Test
    void should_endAndNotifyBoth_when_activeCallOvertime() {
        when(callMapper.selectList(any())).thenReturn(List.of(), List.of(call(CallStatus.ACTIVE)));
        when(callMapper.update(isNull(), any())).thenReturn(1);

        timeoutService.sweep();

        verify(callLockService).unlock(CALLER_ID, CALL_ID);
        verify(callLockService).unlock(CALLEE_ID, CALL_ID);
        Map<String, Object> payload = Map.of("callId", CALL_ID);
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLER_ID), eq(WsProtocol.TYPE_CALL_ENDED), eq(payload));
        verify(wsEventPublisher).publishCallEvent(
                eq(CALLEE_ID), eq(WsProtocol.TYPE_CALL_ENDED), eq(payload));
    }

    @Test
    void should_skipWhenConditionalUpdateReturnsZero() {
        when(callMapper.selectList(any())).thenReturn(List.of(call(CallStatus.RINGING)), List.of());
        when(callMapper.update(isNull(), any())).thenReturn(0);

        timeoutService.sweep();

        verify(callLockService, never()).unlock(any(), any());
        verify(wsEventPublisher, never()).publishCallEvent(any(), any(), any());
    }

    private Call call(CallStatus status) {
        Call call = new Call();
        call.setId(CALL_ID);
        call.setRoomName("call_" + CALL_ID);
        call.setConversationId(2001L);
        call.setCallerId(CALLER_ID);
        call.setCalleeId(CALLEE_ID);
        call.setStatus(status.getCode());
        return call;
    }
}
