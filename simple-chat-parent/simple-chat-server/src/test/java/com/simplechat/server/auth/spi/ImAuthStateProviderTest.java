package com.simplechat.server.auth.spi;

import com.example.auth.core.model.AuthState;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 账号状态单元测试。
 */
@ExtendWith(MockitoExtension.class)
class ImAuthStateProviderTest {

    @Mock
    private UserService userService;

    private ImAuthStateProvider stateProvider;

    @BeforeEach
    void setUp() {
        stateProvider = new ImAuthStateProvider(userService);
    }

    @Test
    void should_enabled_when_userNormal() {
        when(userService.getById(1001L)).thenReturn(user(0, 0));

        AuthState state = stateProvider.load("app", 1001L);

        assertTrue(state.enabled());
    }

    @Test
    void should_disabled_when_userMissing() {
        when(userService.getById(1001L)).thenReturn(null);

        AuthState state = stateProvider.load("app", 1001L);

        assertFalse(state.enabled());
    }

    @Test
    void should_disabled_when_userDisabled() {
        when(userService.getById(1001L)).thenReturn(user(1, 0));

        AuthState state = stateProvider.load("app", 1001L);

        assertFalse(state.enabled());
    }

    @Test
    void should_disabled_when_userDeleted() {
        when(userService.getById(1001L)).thenReturn(user(0, 1));

        AuthState state = stateProvider.load("app", 1001L);

        assertFalse(state.enabled());
    }

    private User user(int status, int isDeleted) {
        User user = new User();
        user.setId(1001L);
        user.setStatus(status);
        user.setIsDeleted(isDeleted);
        return user;
    }
}
