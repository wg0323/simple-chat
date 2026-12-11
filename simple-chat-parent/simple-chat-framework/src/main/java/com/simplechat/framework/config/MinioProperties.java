package com.simplechat.framework.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MinIO 配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "simple-chat.minio")
public class MinioProperties {

    /** 服务地址，如 http://127.0.0.1:9000。 */
    private String endpoint;

    /** Access Key。 */
    private String accessKey;

    /** Secret Key。 */
    private String secretKey;

    /** 媒体桶名。 */
    private String bucket;
}
