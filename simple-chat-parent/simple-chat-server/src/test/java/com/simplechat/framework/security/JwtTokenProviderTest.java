package com.simplechat.framework.security;

import com.simplechat.common.exception.BizException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JWT 生成与解析测试。
 */
class JwtTokenProviderTest {

    private JwtProperties properties(long expireHours) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("simple-chat-test-secret-0123456789abcdef");
        properties.setExpireHours(expireHours);
        return properties;
    }

    @Test
    void should_createAndParseToken_when_tokenValid() {
        JwtTokenProvider provider = new JwtTokenProvider(properties(1));

        String token = provider.createToken(1001L, "alice");
        AuthUser user = provider.parse(token);

        assertEquals(1001L, user.id());
        assertEquals("alice", user.username());
        assertTrue(user.jti() != null && !user.jti().isEmpty());
    }

    @Test
    void should_throwUnauthorized_when_tokenExpired() {
        JwtTokenProvider provider = new JwtTokenProvider(properties(-1));

        String token = provider.createToken(1001L, "alice");

        assertThrows(BizException.class, () -> provider.parse(token));
    }
}
