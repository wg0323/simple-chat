package com.simplechat.server.call.service.impl;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.call.config.LiveKitProperties;
import com.simplechat.server.call.entity.Call;
import com.simplechat.server.call.enums.CallStatus;
import com.simplechat.server.call.mapper.CallMapper;
import com.simplechat.server.call.service.CallTokenService;
import com.simplechat.server.call.vo.CallTokenVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import io.livekit.server.AccessToken;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * LiveKit 访问令牌实现：HS256 JWT，房间级最小授权。
 */
@Service
@RequiredArgsConstructor
public class CallTokenServiceImpl implements CallTokenService {

    private static final long MILLIS_PER_SECOND = 1000L;

    private final CallMapper callMapper;
    private final UserService userService;
    private final LiveKitProperties liveKitProperties;

    @Override
    public CallTokenVO createToken(Long userId, Long callId) {
        Call call = callMapper.selectById(callId);
        if (call == null) {
            throw new BizException(ErrorCode.CALL_NOT_FOUND);
        }
        if (!call.getCallerId().equals(userId) && !call.getCalleeId().equals(userId)) {
            throw new BizException(ErrorCode.CALL_FORBIDDEN);
        }
        if (call.getStatus() == null || call.getStatus() != CallStatus.ACTIVE.getCode()) {
            throw new BizException(ErrorCode.CALL_STATE_INVALID, "通话未接通");
        }
        User user = userService.getById(userId);
        AccessToken accessToken = new AccessToken(
                liveKitProperties.getApiKey(), liveKitProperties.getApiSecret());
        accessToken.setIdentity(String.valueOf(userId));
        accessToken.setName(resolveDisplayName(user, userId));
        accessToken.setTtl(liveKitProperties.getTokenTtlSeconds() * MILLIS_PER_SECOND);
        accessToken.addGrants(new RoomJoin(true), new RoomName(call.getRoomName()));

        CallTokenVO vo = new CallTokenVO();
        vo.setUrl(liveKitProperties.getUrl());
        vo.setRoomName(call.getRoomName());
        vo.setToken(accessToken.toJwt());
        vo.setExpiresInSeconds(liveKitProperties.getTokenTtlSeconds());
        return vo;
    }

    private String resolveDisplayName(User user, Long userId) {
        if (user != null && user.getNickname() != null && !user.getNickname().isBlank()) {
            return user.getNickname();
        }
        return String.valueOf(userId);
    }
}
