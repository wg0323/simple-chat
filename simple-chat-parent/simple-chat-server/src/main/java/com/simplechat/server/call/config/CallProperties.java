package com.simplechat.server.call.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 一对一视频通话配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "simple-chat.call")
public class CallProperties {

    /**
     * 响铃超时秒数，超时后服务端标记为超时未接。
     */
    private int ringTimeoutSeconds;

    /**
     * 响铃期间用户通话占位的 Redis 锁 TTL 秒数。
     */
    private long lockTtlSeconds;

    /**
     * 接通后延长后的用户通话占位锁 TTL 秒数。
     */
    private long activeLockTtlSeconds;

    /**
     * 单次通话最长秒数，超过后由定时任务兜底结束。
     */
    private long maxCallSeconds;
}
