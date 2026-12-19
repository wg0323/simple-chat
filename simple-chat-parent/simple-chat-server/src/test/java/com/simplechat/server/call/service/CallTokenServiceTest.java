package com.simplechat.server.call.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.call.config.LiveKitProperties;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.impl.CallTokenServiceImpl;
import com.simplechat.server.call.vo.CallTokenVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * LiveKit 访问令牌服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class CallTokenServiceTest {

    private static final String API_KEY = "devkey";
    private static final String API_SECRET = "simple-chat-dev-livekit-secret-0123456789";
    private static final String LIVEKIT_URL = "ws://192.168.0.150:7880";
    private static final Long CALLER_ID = 1001L;
    private static final Long CALLEE_ID = 1002L;
    private static final Long CALL_ID = 9001L;

    @Mock
    private CallMapper callMapper;

    @Mock
    private UserService userService;

    private CallTokenServiceImpl callTokenService;

    @BeforeEach
    void setUp() {
        LiveKitProperties properties = new LiveKitProperties();
        properties.setUrl(LIVEKIT_URL);
        properties.setApiKey(API_KEY);
        properties.setApiSecret(API_SECRET);
        properties.setTokenTtlSeconds(600L);
        callTokenService = new CallTokenServiceImpl(callMapper, userService, properties);
    }

    @Test
    void should_issueJwtWithRoomGrant_when_callActive() throws Exception {
        when(callMapper.selectById(CALL_ID)).thenReturn(activeCall());
        User user = new User();
        user.setId(CALLER_ID);
        user.setNickname("小明");
        when(userService.getById(CALLER_ID)).thenReturn(user);

        CallTokenVO vo = callTokenService.createToken(CALLER_ID, CALL_ID);

        assertEquals(LIVEKIT_URL, vo.getUrl());
        assertEquals("call_" + CALL_ID, vo.getRoomName());
        assertEquals(600L, vo.getExpiresInSeconds());
        String[] parts = vo.getToken().split("\\.");
        assertEquals(3, parts.length);
        String payloadJson = new String(
                Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        JsonNode payload = new ObjectMapper().readTree(payloadJson);
        assertEquals(API_KEY, payload.get("iss").asText());
        assertEquals(String.valueOf(CALLER_ID), payload.get("sub").asText());
        assertEquals("小明", payload.get("name").asText());
        assertEquals("call_" + CALL_ID, payload.get("video").get("room").asText());
        assertTrue(payload.get("video").get("roomJoin").asBoolean());
        long expiresIn = payload.get("exp").asLong() - System.currentTimeMillis() / 1000L;
        assertTrue(expiresIn >= 590L && expiresIn <= 600L);
    }

    @Test
    void should_throwStateInvalid_when_callNotActive() {
        Call call = activeCall();
        call.setStatus(CallStatus.RINGING.getCode());
        when(callMapper.selectById(CALL_ID)).thenReturn(call);

        BizException exception = assertThrows(BizException.class,
                () -> callTokenService.createToken(CALLER_ID, CALL_ID));

        assertEquals(ErrorCode.CALL_STATE_INVALID, exception.getErrorCode());
    }

    @Test
    void should_throwForbidden_when_userNotParticipant() {
        when(callMapper.selectById(CALL_ID)).thenReturn(activeCall());

        BizException exception = assertThrows(BizException.class,
                () -> callTokenService.createToken(3003L, CALL_ID));

        assertEquals(ErrorCode.CALL_FORBIDDEN, exception.getErrorCode());
    }

    @Test
    void should_throwNotFound_when_callMissing() {
        when(callMapper.selectById(CALL_ID)).thenReturn(null);

        BizException exception = assertThrows(BizException.class,
                () -> callTokenService.createToken(CALLEE_ID, CALL_ID));

        assertEquals(ErrorCode.CALL_NOT_FOUND, exception.getErrorCode());
    }

    private Call activeCall() {
        Call call = new Call();
        call.setId(CALL_ID);
        call.setRoomName("call_" + CALL_ID);
        call.setConversationId(2001L);
        call.setCallerId(CALLER_ID);
        call.setCalleeId(CALLEE_ID);
        call.setStatus(CallStatus.ACTIVE.getCode());
        return call;
    }
}
