package com.simplechat.server.call.service.impl;

import com.simplechat.server.call.config.CallProperties;
import com.simplechat.server.call.service.CallLockService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;

/**
 * 用户通话占位锁实现：Redis SET NX + 归属校验 Lua。
 */
@Service
@RequiredArgsConstructor
public class CallLockServiceImpl implements CallLockService {

    private static final String LOCK_KEY_PREFIX = "im:call:user:";
    private static final long MILLIS_PER_SECOND = 1000L;
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);
    private static final DefaultRedisScript<Long> RENEW_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('pexpire', KEYS[1], ARGV[2]) else return 0 end",
            Long.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final CallProperties callProperties;

    @Override
    public boolean tryLock(Long userId, Long callId) {
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(
                lockKey(userId),
                callId.toString(),
                Duration.ofSeconds(callProperties.getLockTtlSeconds()));
        return Boolean.TRUE.equals(locked);
    }

    @Override
    public void markActive(Long userId, Long callId) {
        long ttlMillis = callProperties.getActiveLockTtlSeconds() * MILLIS_PER_SECOND;
        stringRedisTemplate.execute(
                RENEW_SCRIPT,
                Collections.singletonList(lockKey(userId)),
                callId.toString(),
                String.valueOf(ttlMillis));
    }

    @Override
    public void unlock(Long userId, Long callId) {
        stringRedisTemplate.execute(
                UNLOCK_SCRIPT,
                Collections.singletonList(lockKey(userId)),
                callId.toString());
    }

    private String lockKey(Long userId) {
        return LOCK_KEY_PREFIX + userId;
    }
}
