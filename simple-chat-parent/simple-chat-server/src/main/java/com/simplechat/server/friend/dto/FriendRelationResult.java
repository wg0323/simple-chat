package com.simplechat.server.friend.dto;

import com.simplechat.server.friend.enums.FriendRelation;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 当前用户与目标用户的关系解析结果。
 */
@Data
@AllArgsConstructor
public class FriendRelationResult {

    /** 关系状态。 */
    private FriendRelation relation;

    /** 待处理好友申请 ID，无则为 null。 */
    private Long pendingRequestId;
}
