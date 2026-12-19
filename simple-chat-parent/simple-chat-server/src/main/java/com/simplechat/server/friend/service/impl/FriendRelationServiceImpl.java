package com.simplechat.server.friend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simplechat.server.friend.dto.FriendRelationResult;
import com.simplechat.server.friend.entity.FriendRequest;
import com.simplechat.server.friend.entity.Friendship;
import com.simplechat.server.friend.enums.FriendRelation;
import com.simplechat.server.friend.mapper.FriendRequestMapper;
import com.simplechat.server.friend.mapper.FriendshipMapper;
import com.simplechat.server.friend.service.FriendRelationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 好友关系解析实现。
 */
@Service
@RequiredArgsConstructor
public class FriendRelationServiceImpl implements FriendRelationService {

    private static final int STATUS_PENDING = 0;

    private final FriendRequestMapper friendRequestMapper;
    private final FriendshipMapper friendshipMapper;

    @Override
    public FriendRelationResult resolve(Long currentUserId, Long targetUserId) {
        if (Objects.equals(currentUserId, targetUserId)) {
            return new FriendRelationResult(FriendRelation.SELF, null);
        }
        if (friendshipMapper.selectCount(new LambdaQueryWrapper<Friendship>()
                .eq(Friendship::getUserId, currentUserId)
                .eq(Friendship::getFriendId, targetUserId)) > 0) {
            return new FriendRelationResult(FriendRelation.FRIEND, null);
        }
        FriendRequest outgoing = findPending(currentUserId, targetUserId);
        if (outgoing != null) {
            return new FriendRelationResult(FriendRelation.REQUESTED, outgoing.getId());
        }
        FriendRequest incoming = findPending(targetUserId, currentUserId);
        if (incoming != null) {
            return new FriendRelationResult(FriendRelation.INCOMING, incoming.getId());
        }
        return new FriendRelationResult(FriendRelation.NONE, null);
    }

    private FriendRequest findPending(Long fromUserId, Long toUserId) {
        return friendRequestMapper.selectOne(new LambdaQueryWrapper<FriendRequest>()
                .eq(FriendRequest::getFromUserId, fromUserId)
                .eq(FriendRequest::getToUserId, toUserId)
                .eq(FriendRequest::getStatus, STATUS_PENDING));
    }
}
