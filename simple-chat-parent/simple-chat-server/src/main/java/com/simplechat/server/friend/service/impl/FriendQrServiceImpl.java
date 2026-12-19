package com.simplechat.server.friend.service.impl;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.friend.config.FriendQrProperties;
import com.simplechat.server.friend.dto.FriendRelationResult;
import com.simplechat.server.friend.service.FriendQrService;
import com.simplechat.server.friend.service.FriendRelationService;
import com.simplechat.server.friend.vo.FriendQrCodeVO;
import com.simplechat.server.friend.vo.FriendQrProfileVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;

/**
 * 好友二维码服务实现：无状态 HMAC 令牌 + im_user.friend_qr_version 撤销。
 */
@Service
@RequiredArgsConstructor
public class FriendQrServiceImpl implements FriendQrService {

    private static final String TOKEN_VERSION = "scf1";
    private static final String QR_CONTENT_PREFIX = "simplechat://friend?token=";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String INVALID_QR_MESSAGE = "二维码无效或已过期";
    private static final String INACTIVE_USER_MESSAGE = "用户不存在或已停用";
    private static final int MAX_TOKEN_LENGTH = 512;
    private static final int USER_STATUS_NORMAL = 0;
    private static final int USER_NOT_DELETED = 0;

    private final UserService userService;
    private final FriendRelationService friendRelationService;
    private final FriendQrProperties properties;

    @Override
    public FriendQrCodeVO generateCode(Long userId) {
        User user = requireActiveUser(userId);
        long expiresAt = Instant.now().getEpochSecond() + properties.getTtl().toSeconds();
        String payload = TOKEN_VERSION + "." + user.getId() + "." + expiresAt + "." + versionOf(user);
        FriendQrCodeVO vo = new FriendQrCodeVO();
        vo.setContent(QR_CONTENT_PREFIX + payload + "." + sign(payload));
        vo.setExpiresAt(LocalDateTime.ofInstant(Instant.ofEpochSecond(expiresAt), ZoneId.systemDefault()));
        return vo;
    }

    @Override
    public FriendQrProfileVO resolve(Long currentUserId, String token) {
        TokenPayload payload = parseAndVerify(token);
        if (payload == null || payload.expiresAt() < Instant.now().getEpochSecond()) {
            throw new BizException(ErrorCode.PARAM_INVALID, INVALID_QR_MESSAGE);
        }
        User target = userService.getById(payload.userId());
        if (!isActive(target)) {
            throw new BizException(ErrorCode.NOT_FOUND, INACTIVE_USER_MESSAGE);
        }
        if (versionOf(target) != payload.version()) {
            throw new BizException(ErrorCode.PARAM_INVALID, INVALID_QR_MESSAGE);
        }
        return buildProfile(currentUserId, target);
    }

    @Override
    public void resetCode(Long userId) {
        if (userService.resetFriendQrVersion(userId) == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
    }

    private FriendQrProfileVO buildProfile(Long currentUserId, User target) {
        FriendQrProfileVO vo = new FriendQrProfileVO();
        vo.setUserId(target.getId());
        vo.setUsername(target.getUsername());
        vo.setNickname(target.getNickname());
        vo.setAvatarFileId(target.getAvatarFileId());
        vo.setSignature(target.getSignature());
        FriendRelationResult relation = friendRelationService.resolve(currentUserId, target.getId());
        vo.setRelation(relation.getRelation());
        vo.setPendingRequestId(relation.getPendingRequestId());
        return vo;
    }

    private TokenPayload parseAndVerify(String token) {
        if (!StringUtils.hasText(token) || token.length() > MAX_TOKEN_LENGTH) {
            return null;
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 5 || !TOKEN_VERSION.equals(parts[0])) {
            return null;
        }
        Long userId;
        long expiresAt;
        int version;
        try {
            userId = Long.parseLong(parts[1]);
            expiresAt = Long.parseLong(parts[2]);
            version = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            return null;
        }
        if (userId <= 0 || expiresAt <= 0 || version < 0) {
            return null;
        }
        String payload = parts[0] + "." + parts[1] + "." + parts[2] + "." + parts[3];
        String expected = sign(payload);
        boolean signatureValid = MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                parts[4].getBytes(StandardCharsets.UTF_8));
        if (!signatureValid) {
            return null;
        }
        return new TokenPayload(userId, expiresAt, version);
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(properties.getSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("好友二维码签名失败", e);
        }
    }

    private User requireActiveUser(Long userId) {
        User user = userService.getById(userId);
        if (!isActive(user)) {
            throw new BizException(ErrorCode.NOT_FOUND, INACTIVE_USER_MESSAGE);
        }
        return user;
    }

    private boolean isActive(User user) {
        return user != null
                && Integer.valueOf(USER_STATUS_NORMAL).equals(user.getStatus())
                && Integer.valueOf(USER_NOT_DELETED).equals(user.getIsDeleted());
    }

    private int versionOf(User user) {
        return user.getFriendQrVersion() == null ? 0 : user.getFriendQrVersion();
    }

    private record TokenPayload(Long userId, long expiresAt, int version) {
    }
}
