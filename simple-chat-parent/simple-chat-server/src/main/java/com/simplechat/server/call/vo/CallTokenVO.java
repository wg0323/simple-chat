package com.simplechat.server.call.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * LiveKit 房间访问令牌。
 */
@Data
@Schema(description = "LiveKit 房间访问令牌")
public class CallTokenVO {

    @Schema(description = "LiveKit 信令地址")
    private String url;

    @Schema(description = "LiveKit 房间名")
    private String roomName;

    @Schema(description = "LiveKit 访问 JWT")
    private String token;

    @Schema(description = "令牌有效期（秒）")
    private long expiresInSeconds;
}
