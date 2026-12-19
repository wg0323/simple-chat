package com.simplechat.server.friend.vo;

import com.simplechat.server.friend.enums.FriendRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 扫码解析结果。
 */
@Data
@Schema(description = "扫码解析结果")
public class FriendQrProfileVO {

    @Schema(description = "用户 ID", type = "string")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像文件 ID", type = "string")
    private Long avatarFileId;

    @Schema(description = "个性签名")
    private String signature;

    @Schema(description = "与当前用户的关系：SELF-本人，FRIEND-已是好友，REQUESTED-我已发送申请，"
            + "INCOMING-对方已向我发送申请，NONE-可添加")
    private FriendRelation relation;

    @Schema(description = "待处理好友申请 ID（relation 为 REQUESTED 或 INCOMING 时返回）", type = "string")
    private Long pendingRequestId;
}
