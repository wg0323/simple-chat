package com.simplechat.server.user.vo;

import com.simplechat.server.friend.enums.FriendRelation;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 用户资料与关系状态。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Schema(description = "用户资料与关系状态")
public class UserProfileVO extends UserVO {

    @Schema(description = "与当前用户的关系：SELF-本人，FRIEND-已是好友，REQUESTED-我已发送申请，"
            + "INCOMING-对方已向我发送申请，NONE-可添加")
    private FriendRelation relation;

    @Schema(description = "待处理好友申请 ID（relation 为 REQUESTED 或 INCOMING 时返回）", type = "string")
    private Long pendingRequestId;
}
