package com.simplechat.server.friend.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * 好友二维码配置。
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "simple-chat.friend.qr")
public class FriendQrProperties {

    /**
     * 二维码签名密钥，生产环境必须替换。
     */
    @NotBlank(message = "好友二维码签名密钥不能为空")
    private String secret;

    /**
     * 二维码有效期。
     */
    private Duration ttl = Duration.ofDays(7);
}
