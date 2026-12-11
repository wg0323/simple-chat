package com.simplechat.server.auth.service.impl;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.common.util.BeanUtils;
import com.simplechat.framework.security.AuthUser;
import com.simplechat.framework.security.JwtTokenProvider;
import com.simplechat.framework.security.TokenBlacklistService;
import com.simplechat.server.auth.dto.LoginRequest;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.AuthService;
import com.simplechat.server.auth.vo.TokenVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 认证服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final int STATUS_NORMAL = 0;
    private static final int NOT_DELETED = 0;

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    public TokenVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        if (userService.getByUsername(username) != null) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.hasText(request.getNickname())
                ? request.getNickname().trim() : username);
        user.setSignature("");
        user.setStatus(STATUS_NORMAL);
        user.setIsDeleted(NOT_DELETED);
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        if (!userService.save(user)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "注册失败");
        }
        return buildToken(user);
    }

    @Override
    public TokenVO login(LoginRequest request) {
        User user = userService.getByUsername(request.getUsername().trim());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.PASSWORD_ERROR);
        }
        if (Integer.valueOf(1).equals(user.getStatus())) {
            throw new BizException(ErrorCode.USER_DISABLED);
        }
        return buildToken(user);
    }

    @Override
    public void logout(String authorizationHeader) {
        if (!StringUtils.hasText(authorizationHeader) || !authorizationHeader.startsWith(BEARER_PREFIX)) {
            return;
        }
        try {
            AuthUser authUser = jwtTokenProvider.parse(
                    authorizationHeader.substring(BEARER_PREFIX.length()));
            tokenBlacklistService.blacklist(authUser);
        } catch (BizException e) {
            log.warn("登出令牌无效，忽略");
        }
    }

    @Override
    public UserVO currentUser(Long userId) {
        return userService.getProfile(userId);
    }

    private TokenVO buildToken(User user) {
        String accessToken = jwtTokenProvider.createToken(user.getId(), user.getUsername());
        UserVO userVO = BeanUtils.toBean(user, UserVO.class);
        return TokenVO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn((int) jwtTokenProvider.getExpireSeconds())
                .user(userVO)
                .build();
    }
}
