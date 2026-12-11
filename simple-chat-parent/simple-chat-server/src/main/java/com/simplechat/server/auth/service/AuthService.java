package com.simplechat.server.auth.service;

import com.simplechat.server.auth.dto.LoginRequest;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.vo.TokenVO;
import com.simplechat.server.user.vo.UserVO;

/**
 * 认证服务。
 */
public interface AuthService {

    TokenVO register(RegisterRequest request);

    TokenVO login(LoginRequest request);

    void logout(String authorizationHeader);

    UserVO currentUser(Long userId);
}
