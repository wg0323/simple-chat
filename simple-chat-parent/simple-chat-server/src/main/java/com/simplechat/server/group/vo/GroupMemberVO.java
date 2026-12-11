package com.simplechat.server.group.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 群成员信息。
 */
@Data
@Schema(description = "群成员信息")
public class GroupMemberVO {

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像文件 ID", type = "string")
    private Long avatarFileId;

    @Schema(description = "角色：0-普通成员，1-群主")
    private Integer role;
}
