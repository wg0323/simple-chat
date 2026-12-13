package com.simplechat.server.auth.service;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.impl.AuthServiceImpl;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 认证服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userService, passwordEncoder);
    }

    @Test
    void should_registerSuccess_when_usernameAvailable() {
        RegisterRequest request = registerRequest("alice", "123456", "Alice");
        when(userService.getByUsername("alice")).thenReturn(null);
        when(userService.save(any(User.class))).thenReturn(true);

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("alice", saved.getUsername());
        assertEquals("Alice", saved.getNickname());
        assertTrue(passwordEncoder.matches("123456", saved.getPasswordHash()));
        assertEquals(0, saved.getStatus());
        assertEquals(0, saved.getIsDeleted());
    }

    @Test
    void should_useUsernameAsNickname_when_nicknameBlank() {
        RegisterRequest request = registerRequest("alice", "123456", " ");
        when(userService.getByUsername("alice")).thenReturn(null);
        when(userService.save(any(User.class))).thenReturn(true);

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userService).save(captor.capture());
        assertEquals("alice", captor.getValue().getNickname());
    }

    @Test
    void should_throwUsernameExists_when_usernameTaken() {
        RegisterRequest request = registerRequest("alice", "123456", "Alice");
        User existing = new User();
        existing.setId(1001L);
        existing.setUsername("alice");
        when(userService.getByUsername("alice")).thenReturn(existing);

        BizException exception = assertThrows(BizException.class, () -> authService.register(request));

        assertEquals(ErrorCode.USERNAME_EXISTS, exception.getErrorCode());
    }

    @Test
    void should_throwSystemError_when_saveFails() {
        RegisterRequest request = registerRequest("alice", "123456", "Alice");
        when(userService.getByUsername("alice")).thenReturn(null);
        when(userService.save(any(User.class))).thenReturn(false);

        BizException exception = assertThrows(BizException.class, () -> authService.register(request));

        assertEquals(ErrorCode.SYSTEM_ERROR, exception.getErrorCode());
    }

    @Test
    void should_returnProfile_when_currentUserExists() {
        UserVO profile = new UserVO();
        profile.setId(1001L);
        profile.setUsername("alice");
        when(userService.getProfile(1001L)).thenReturn(profile);

        UserVO result = authService.currentUser(1001L);

        assertNotNull(result);
        assertEquals("alice", result.getUsername());
    }

    private RegisterRequest registerRequest(String username, String password, String nickname) {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(username);
        request.setPassword(password);
        request.setNickname(nickname);
        return request;
    }
}
