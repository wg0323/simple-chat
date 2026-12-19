package com.simplechat.server.friend.service;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.friend.config.FriendQrProperties;
import com.simplechat.server.friend.entity.FriendRequest;
import com.simplechat.server.friend.enums.FriendRelation;
import com.simplechat.server.friend.mapper.FriendRequestMapper;
import com.simplechat.server.friend.mapper.FriendshipMapper;
import com.simplechat.server.friend.service.impl.FriendQrServiceImpl;
import com.simplechat.server.friend.service.impl.FriendRelationServiceImpl;
import com.simplechat.server.friend.vo.FriendQrCodeVO;
import com.simplechat.server.friend.vo.FriendQrProfileVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 好友二维码服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class FriendQrServiceTest {

    private static final String SECRET = "test-friend-qr-secret-0123456789abcdef";
    private static final String TOKEN_PREFIX = "simplechat://friend?token=";

    @Mock
    private UserService userService;

    @Mock
    private FriendRequestMapper friendRequestMapper;

    @Mock
    private FriendshipMapper friendshipMapper;

    private FriendQrServiceImpl friendQrService;

    @BeforeEach
    void setUp() {
        FriendQrProperties properties = new FriendQrProperties();
        properties.setSecret(SECRET);
        properties.setTtl(Duration.ofDays(7));
        FriendRelationServiceImpl relationService =
                new FriendRelationServiceImpl(friendRequestMapper, friendshipMapper);
        friendQrService = new FriendQrServiceImpl(userService, relationService, properties);
    }

    @Test
    void should_generateSignedContentWithSevenDayTtl_when_generateCode() {
        when(userService.getById(1001L)).thenReturn(activeUser(1001L, 0));
        LocalDateTime before = LocalDateTime.now().plusDays(7).minusSeconds(2);

        FriendQrCodeVO code = friendQrService.generateCode(1001L);

        assertTrue(code.getContent().startsWith(TOKEN_PREFIX + "scf1.1001."));
        assertTrue(code.getExpiresAt().isAfter(before));
        assertTrue(code.getExpiresAt().isBefore(LocalDateTime.now().plusDays(7).plusSeconds(2)));
    }

    @Test
    void should_resolveProfileWithNoneRelation_when_scanValidToken() {
        when(userService.getById(1002L)).thenReturn(activeUser(1002L, 0));
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(null);

        FriendQrProfileVO profile = friendQrService.resolve(1001L, token(1002L, future(), 0));

        assertEquals(Long.valueOf(1002L), profile.getUserId());
        assertEquals("bobby", profile.getUsername());
        assertEquals("Bobby", profile.getNickname());
        assertEquals("Hi", profile.getSignature());
        assertEquals(FriendRelation.NONE, profile.getRelation());
        assertNull(profile.getPendingRequestId());
    }

    @Test
    void should_returnSelf_when_scanOwnToken() {
        when(userService.getById(1001L)).thenReturn(activeUser(1001L, 0));

        FriendQrProfileVO profile = friendQrService.resolve(1001L, token(1001L, future(), 0));

        assertEquals(FriendRelation.SELF, profile.getRelation());
        assertNull(profile.getPendingRequestId());
    }

    @Test
    void should_returnFriend_when_alreadyFriends() {
        when(userService.getById(1002L)).thenReturn(activeUser(1002L, 0));
        when(friendshipMapper.selectCount(any())).thenReturn(1L);

        FriendQrProfileVO profile = friendQrService.resolve(1001L, token(1002L, future(), 0));

        assertEquals(FriendRelation.FRIEND, profile.getRelation());
        assertNull(profile.getPendingRequestId());
    }

    @Test
    void should_returnRequested_when_outgoingPendingExists() {
        FriendRequest outgoing = pendingRequest(55L, 1001L, 1002L);
        when(userService.getById(1002L)).thenReturn(activeUser(1002L, 0));
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(outgoing);

        FriendQrProfileVO profile = friendQrService.resolve(1001L, token(1002L, future(), 0));

        assertEquals(FriendRelation.REQUESTED, profile.getRelation());
        assertEquals(Long.valueOf(55L), profile.getPendingRequestId());
    }

    @Test
    void should_returnIncoming_when_incomingPendingExists() {
        FriendRequest incoming = pendingRequest(66L, 1002L, 1001L);
        when(userService.getById(1002L)).thenReturn(activeUser(1002L, 0));
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(null, incoming);

        FriendQrProfileVO profile = friendQrService.resolve(1001L, token(1002L, future(), 0));

        assertEquals(FriendRelation.INCOMING, profile.getRelation());
        assertEquals(Long.valueOf(66L), profile.getPendingRequestId());
    }

    @Test
    void should_rejectExpiredToken_when_resolve() {
        long expiredAt = Instant.now().getEpochSecond() - 1;

        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resolve(1001L, token(1002L, expiredAt, 0)));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
        assertEquals("二维码无效或已过期", exception.getMessage());
    }

    @Test
    void should_rejectTamperedToken_when_resolve() {
        String valid = token(1002L, future(), 0);
        String tampered = valid.substring(0, valid.length() - 1)
                + (valid.endsWith("A") ? "B" : "A");

        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resolve(1001L, tampered));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
        assertEquals("二维码无效或已过期", exception.getMessage());
    }

    @Test
    void should_rejectMalformedToken_when_resolve() {
        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resolve(1001L, "not-a-valid-token"));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectVersionMismatch_when_qrReset() {
        when(userService.getById(1002L)).thenReturn(activeUser(1002L, 1));

        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resolve(1001L, token(1002L, future(), 0)));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
        assertEquals("二维码无效或已过期", exception.getMessage());
    }

    @Test
    void should_rejectInactiveUser_when_resolve() {
        User disabled = activeUser(1002L, 0);
        disabled.setStatus(1);
        when(userService.getById(1002L)).thenReturn(disabled);

        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resolve(1001L, token(1002L, future(), 0)));

        assertEquals(ErrorCode.NOT_FOUND, exception.getErrorCode());
        assertEquals("用户不存在或已停用", exception.getMessage());
    }

    @Test
    void should_incrementVersion_when_resetCode() {
        when(userService.resetFriendQrVersion(1001L)).thenReturn(1);

        friendQrService.resetCode(1001L);

        verify(userService).resetFriendQrVersion(1001L);
    }

    @Test
    void should_throwNotFound_when_resetMissingUser() {
        when(userService.resetFriendQrVersion(9999L)).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> friendQrService.resetCode(9999L));

        assertEquals(ErrorCode.NOT_FOUND, exception.getErrorCode());
    }

    private User activeUser(Long id, int friendQrVersion) {
        User user = new User();
        user.setId(id);
        user.setUsername(id == 1001L ? "alice" : "bobby");
        user.setNickname(id == 1001L ? "Alice" : "Bobby");
        user.setSignature("Hi");
        user.setStatus(0);
        user.setIsDeleted(0);
        user.setFriendQrVersion(friendQrVersion);
        return user;
    }

    private FriendRequest pendingRequest(Long id, Long fromUserId, Long toUserId) {
        FriendRequest request = new FriendRequest();
        request.setId(id);
        request.setFromUserId(fromUserId);
        request.setToUserId(toUserId);
        request.setStatus(0);
        return request;
    }

    private long future() {
        return Instant.now().getEpochSecond() + 3600;
    }

    private String token(long userId, long expiresAt, int version) {
        String payload = "scf1." + userId + "." + expiresAt + "." + version;
        return payload + "." + sign(payload);
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("测试签名失败", e);
        }
    }
}
