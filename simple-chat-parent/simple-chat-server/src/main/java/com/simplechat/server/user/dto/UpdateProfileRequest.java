package com.simplechat.server.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改个人资料请求。
 */
@Data
@Schema(description = "修改个人资料请求")
public class UpdateProfileRequest {

    @Schema(description = "昵称，1~32 个字符；不传表示不修改", example = "Alice")
    @Size(max = 32, message = "昵称长度不能超过 32")
    private String nickname;

    @Schema(description = "个性签名，最多 128 个字符；不传表示不修改", example = "Hello IM")
    @Size(max = 128, message = "签名长度不能超过 128")
    private String signature;

    @Schema(description = "头像文件 ID；不传表示不修改", type = "string", example = "1840000000000000001")
    private Long avatarFileId;
}
