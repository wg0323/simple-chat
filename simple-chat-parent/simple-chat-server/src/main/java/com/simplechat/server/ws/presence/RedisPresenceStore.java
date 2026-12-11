package com.simplechat.server.ws.presence;

import com.simplechat.server.ws.config.WsProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis Set 的在线状态存储。
 */
@Component
@RequiredArgsConstructor
public class RedisPresenceStore implements PresenceStore {

    private static final String KEY_PREFIX = "im:online:";

    private final StringRedisTemplate stringRedisTemplate;
    private final WsProperties properties;

    @Override
    public void online(Long userId, String instanceMember) {
        String key = key(userId);
        stringRedisTemplate.opsForSet().add(key, instanceMember);
        stringRedisTemplate.expire(key, properties.getPresenceTtlSeconds(), TimeUnit.SECONDS);
    }

    @Override
    public void refresh(Long userId, String instanceMember) {
        String key = key(userId);
        if (Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(key, instanceMember))) {
            stringRedisTemplate.expire(key, properties.getPresenceTtlSeconds(), TimeUnit.SECONDS);
        }
    }

    @Override
    public void offline(Long userId, String instanceMember) {
        String key = key(userId);
        stringRedisTemplate.opsForSet().remove(key, instanceMember);
        Long size = stringRedisTemplate.opsForSet().size(key);
        if (size != null && size == 0L) {
            stringRedisTemplate.delete(key);
        }
    }

    private String key(Long userId) {
        return KEY_PREFIX + userId;
    }
}
