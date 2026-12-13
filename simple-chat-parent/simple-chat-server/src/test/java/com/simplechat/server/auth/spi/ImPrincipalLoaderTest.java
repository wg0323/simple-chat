package com.simplechat.server.auth.spi;

import com.example.auth.core.config.GrantType;
import com.example.auth.core.error.AuthErrorCode;
import com.example.auth.core.error.AuthException;
import com.example.auth.core.model.AuthPrincipal;
import com.example.auth.core.model.LoginCommand;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 登录身份加载单元测试。
 */
@ExtendWith(MockitoExtension.class)
class ImPrincipalLoaderTest {

    @Mock
    private UserService userService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private ImPrincipalLoader principalLoader;

    @BeforeEach
    void setUp() {
        principalLoader = new ImPrincipalLoader(userService, passwordEncoder);
    }

    @Test
    void should_throwUnsupportedGrant_when_grantNotPassword() {
        LoginCommand command = command(GrantType.SMS, "alice", null);

        AuthException exception = assertThrows(AuthException.class, () -> principalLoader.load(command));

        assertEquals(AuthErrorCode.GRANT_UNSUPPORTED, exception.getErrorCode());
    }

    @Test
    void should_throwLoginFailed_when_userMissing() {
        when(userService.getByUsername("alice")).thenReturn(null);

        AuthException exception = assertThrows(AuthException.class,
                () -> principalLoader.load(command(GrantType.PASSWORD, "alice", "123456")));

        assertEquals(AuthErrorCode.LOGIN_FAILED, exception.getErrorCode());
    }

    @Test
    void should_throwLoginFailed_when_passwordWrong() {
        when(userService.getByUsername("alice")).thenReturn(user("123456"));

        AuthException exception = assertThrows(AuthException.class,
                () -> principalLoader.load(command(GrantType.PASSWORD, "alice", "wrong")));

        assertEquals(AuthErrorCode.LOGIN_FAILED, exception.getErrorCode());
    }

    @Test
    void should_returnPrincipal_when_passwordMatches() {
        when(userService.getByUsername("alice")).thenReturn(user("123456"));

        AuthPrincipal principal = principalLoader.load(command(GrantType.PASSWORD, "alice", "123456"));

        assertEquals(1001L, principal.userId());
        assertEquals("Alice", principal.displayName());
    }

    private LoginCommand command(GrantType grantType, String username, String password) {
        return LoginCommand.builder()
                .grantType(grantType)
                .username(username)
                .password(password)
                .build();
    }

    private User user(String rawPassword) {
        User user = new User();
        user.setId(1001L);
        user.setUsername("alice");
        user.setNickname("Alice");
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        return user;
    }
}
