package com.simplechat.server.friend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的好友二维码。
 */
@Data
@Schema(description = "我的好友二维码")
public class FriendQrCodeVO {

    @Schema(description = "二维码内容，客户端据此生成二维码图片",
            example = "simplechat://friend?token=scf1.1001.1798000000.0.xxxx")
    private String content;

    @Schema(description = "二维码过期时间")
    private LocalDateTime expiresAt;
}
