package com.simplechat.framework.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "simple-chat.jwt")
public class JwtProperties {

    /** 签名密钥，至少 32 字节。 */
    private String secret;

    /** 令牌有效期（小时）。 */
    private long expireHours = 168;
}
