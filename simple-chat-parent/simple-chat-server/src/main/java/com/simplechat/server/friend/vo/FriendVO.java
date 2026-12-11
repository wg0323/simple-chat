package com.simplechat.server.friend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 好友信息。
 */
@Data
@Schema(description = "好友信息")
public class FriendVO {

    @Schema(description = "好友用户 ID", type = "string")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像文件 ID", type = "string")
    private Long avatarFileId;

    @Schema(description = "个性签名")
    private String signature;

    @Schema(description = "好友备注")
    private String remark;
}
