package com.simplechat.server.auth.service.impl;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.AuthService;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 认证服务实现。
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final int STATUS_NORMAL = 0;
    private static final int NOT_DELETED = 0;

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void register(RegisterRequest request) {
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
    }

    @Override
    public UserVO currentUser(Long userId) {
        return userService.getProfile(userId);
    }
}
