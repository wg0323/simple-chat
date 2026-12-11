package com.simplechat.framework.idempotency;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 幂等配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "idempotent")
public class IdempotencyProperties {

    private int minKeyLength = 8;
    private int maxKeyLength = 128;
    private Duration inProgressTtl = Duration.ofSeconds(30);
    private Duration completedTtl = Duration.ofHours(24);
    private int maxResultBytes = 64 * 1024;
}
