package com.simplechat.framework.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的令牌黑名单，登出后按令牌剩余有效期保存。
 */
@Service
@RequiredArgsConstructor
public class RedisTokenBlacklistService implements TokenBlacklistService {

    private static final String KEY_PREFIX = "simple-chat:token:blacklist:";

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void blacklist(AuthUser user) {
        long ttl = user.expiration().getTime() - System.currentTimeMillis();
        if (ttl <= 0) {
            return;
        }
        stringRedisTemplate.opsForValue()
                .set(KEY_PREFIX + user.jti(), "1", ttl, TimeUnit.MILLISECONDS);
    }

    @Override
    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(KEY_PREFIX + jti));
    }
}
