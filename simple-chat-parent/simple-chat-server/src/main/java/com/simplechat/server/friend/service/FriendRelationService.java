package com.simplechat.server.friend.service;

import com.simplechat.server.friend.dto.FriendRelationResult;

/**
 * 好友关系解析服务。
 */
public interface FriendRelationService {

    /**
     * 解析当前用户与目标用户的关系。
     *
     * @param currentUserId 当前登录用户 ID
     * @param targetUserId  目标用户 ID
     * @return 关系状态与待处理好友申请 ID
     */
    FriendRelationResult resolve(Long currentUserId, Long targetUserId);
}
