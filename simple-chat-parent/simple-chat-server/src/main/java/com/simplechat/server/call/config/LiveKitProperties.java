package com.simplechat.server.call.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LiveKit 服务端配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "simple-chat.livekit")
public class LiveKitProperties {

    /**
     * 客户端连接的 LiveKit 信令地址。
     */
    private String url;

    /**
     * API Key，与 LiveKit 服务端 keys 配置一致。
     */
    private String apiKey;

    /**
     * API Secret，用于签发 HS256 JWT。
     */
    private String apiSecret;

    /**
     * 访问令牌有效期（秒）。
     */
    private long tokenTtlSeconds;
}
