package com.simplechat.server.auth.spi;

import com.example.auth.core.model.AuthState;
import com.example.auth.core.spi.AuthStateProvider;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 账号状态：状态为 0 且未逻辑删除时可用。
 */
@Component
@RequiredArgsConstructor
public class ImAuthStateProvider implements AuthStateProvider {

    private static final int STATUS_NORMAL = 0;
    private static final int NOT_DELETED = 0;

    private final UserService userService;

    @Override
    public AuthState load(String clientId, Long userId) {
        User user = userService.getById(userId);
        if (user == null
                || !Integer.valueOf(STATUS_NORMAL).equals(user.getStatus())
                || !Integer.valueOf(NOT_DELETED).equals(user.getIsDeleted())) {
            return AuthState.disabledState();
        }
        return AuthState.enabledState();
    }
}
