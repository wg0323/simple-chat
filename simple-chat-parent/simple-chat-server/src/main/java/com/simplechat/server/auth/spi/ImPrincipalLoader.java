package com.simplechat.server.auth.spi;

import com.example.auth.core.config.GrantType;
import com.example.auth.core.error.AuthException;
import com.example.auth.core.model.AuthPrincipal;
import com.example.auth.core.model.LoginCommand;
import com.example.auth.core.spi.PrincipalLoader;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 登录身份加载：按用户名查账号并校验 BCrypt 密码。
 */
@Component
@RequiredArgsConstructor
public class ImPrincipalLoader implements PrincipalLoader {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public AuthPrincipal load(LoginCommand command) {
        if (command.grantType() != GrantType.PASSWORD) {
            throw AuthException.unsupportedGrant();
        }
        String username = command.username() == null ? null : command.username().trim();
        User user = userService.getByUsername(username);
        if (user == null) {
            // 账号不存在也执行一次 BCrypt，保持与密码错误一致的耗时
            passwordEncoder.encode(command.password());
            throw AuthException.loginFailed();
        }
        if (!passwordEncoder.matches(command.password(), user.getPasswordHash())) {
            throw AuthException.loginFailed();
        }
        return AuthPrincipal.of(user.getId(), user.getNickname());
    }
}
