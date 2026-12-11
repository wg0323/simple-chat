package com.simplechat.server.auth.service;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.framework.security.JwtProperties;
import com.simplechat.framework.security.JwtTokenProvider;
import com.simplechat.framework.security.TokenBlacklistService;
import com.simplechat.server.auth.dto.LoginRequest;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.impl.AuthServiceImpl;
import com.simplechat.server.auth.vo.TokenVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 认证服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("simple-chat-test-secret-0123456789abcdef");
        properties.setExpireHours(1);
        JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(properties);
        authService = new AuthServiceImpl(userService, passwordEncoder,
                jwtTokenProvider, tokenBlacklistService);
    }

    @Test
    void should_registerSuccess_when_usernameAvailable() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setPassword("123456");
        request.setNickname("Alice");
        when(userService.getByUsername("alice")).thenReturn(null);
        when(userService.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1001L);
            return true;
        });

        TokenVO token = authService.register(request);

        assertNotNull(token.getAccessToken());
        assertEquals("alice", token.getUser().getUsername());
        assertEquals("Alice", token.getUser().getNickname());
    }

    @Test
    void should_throwUsernameExists_when_usernameTaken() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("alice");
        request.setPassword("123456");
        User existing = new User();
        existing.setId(1001L);
        existing.setUsername("alice");
        when(userService.getByUsername("alice")).thenReturn(existing);

        BizException exception = assertThrows(BizException.class, () -> authService.register(request));
        assertEquals(ErrorCode.USERNAME_EXISTS, exception.getErrorCode());
    }

    @Test
    void should_throwPasswordError_when_passwordWrong() {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("wrong");
        User user = new User();
        user.setId(1001L);
        user.setUsername("alice");
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setStatus(0);
        when(userService.getByUsername("alice")).thenReturn(user);

        BizException exception = assertThrows(BizException.class, () -> authService.login(request));
        assertEquals(ErrorCode.PASSWORD_ERROR, exception.getErrorCode());
    }

    @Test
    void should_loginSuccess_when_passwordMatches() {
        LoginRequest request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword("123456");
        User user = new User();
        user.setId(1001L);
        user.setUsername("alice");
        user.setNickname("Alice");
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setStatus(0);
        when(userService.getByUsername("alice")).thenReturn(user);

        TokenVO token = authService.login(request);

        assertNotNull(token.getAccessToken());
        assertEquals("alice", token.getUser().getUsername());
    }
}
