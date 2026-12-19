package com.simplechat.server.friend.enums;

/**
 * 扫码用户与当前用户的关系。
 */
public enum FriendRelation {

    /** 扫码者是本人。 */
    SELF,

    /** 已是好友。 */
    FRIEND,

    /** 我已向对方发送申请，等待对方处理。 */
    REQUESTED,

    /** 对方已向我发送申请，等待我处理。 */
    INCOMING,

    /** 无关系，可发送好友申请。 */
    NONE
}
