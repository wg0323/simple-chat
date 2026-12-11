package com.simplechat.server.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户信息。
 */
@Data
@Schema(description = "用户信息")
public class UserVO {

    @Schema(description = "用户 ID", type = "string", example = "1840000000000000001")
    private Long id;

    @Schema(description = "登录用户名", example = "alice")
    private String username;

    @Schema(description = "昵称", example = "Alice")
    private String nickname;

    @Schema(description = "手机号", example = "13800000000")
    private String phone;

    @Schema(description = "头像文件 ID", type = "string", example = "1840000000000000002")
    private Long avatarFileId;

    @Schema(description = "个性签名", example = "Hello IM")
    private String signature;

    @Schema(description = "状态：0-正常，1-禁用", example = "0")
    private Integer status;

    @Schema(description = "创建时间", example = "2026-12-10 12:00:00")
    private LocalDateTime createTime;
}
