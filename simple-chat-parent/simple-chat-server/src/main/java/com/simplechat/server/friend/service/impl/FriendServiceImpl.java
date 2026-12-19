package com.simplechat.server.friend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.common.util.BeanUtils;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.friend.dto.SendFriendRequestRequest;
import com.simplechat.server.friend.entity.FriendRequest;
import com.simplechat.server.friend.entity.Friendship;
import com.simplechat.server.friend.mapper.FriendRequestMapper;
import com.simplechat.server.friend.mapper.FriendshipMapper;
import com.simplechat.server.friend.service.FriendService;
import com.simplechat.server.friend.vo.FriendRequestVO;
import com.simplechat.server.friend.vo.FriendVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserVO;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 好友服务实现。
 */
@Service
@RequiredArgsConstructor
public class FriendServiceImpl implements FriendService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_ACCEPTED = 1;
    private static final int STATUS_REJECTED = 2;

    private final FriendRequestMapper friendRequestMapper;
    private final FriendshipMapper friendshipMapper;
    private final UserService userService;
    private final ConversationService conversationService;
    private final WsEventPublisher eventPublisher;

    @Override
    public List<UserVO> search(Long currentUserId, String keyword) {
        return userService.search(currentUserId, keyword);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendRequest(Long fromUserId, SendFriendRequestRequest request) {
        Long toUserId = request.getToUserId();
        if (Objects.equals(fromUserId, toUserId)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能添加自己为好友");
        }
        User toUser = userService.getById(toUserId);
        if (toUser == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (areFriends(fromUserId, toUserId)) {
            throw new BizException(ErrorCode.CONFLICT, "已经是好友");
        }
        FriendRequest reverse = friendRequestMapper.selectOne(new LambdaQueryWrapper<FriendRequest>()
                .eq(FriendRequest::getFromUserId, toUserId)
                .eq(FriendRequest::getToUserId, fromUserId)
                .eq(FriendRequest::getStatus, STATUS_PENDING));
        if (reverse != null) {
            throw new BizException(ErrorCode.CONFLICT, "对方已向你发送好友申请");
        }

        FriendRequest existing = friendRequestMapper.selectOne(new LambdaQueryWrapper<FriendRequest>()
                .eq(FriendRequest::getFromUserId, fromUserId)
                .eq(FriendRequest::getToUserId, toUserId));
        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            if (existing.getStatus() == STATUS_ACCEPTED) {
                throw new BizException(ErrorCode.CONFLICT, "已经是好友");
            }
            if (existing.getStatus() == STATUS_PENDING) {
                throw new BizException(ErrorCode.CONFLICT, "申请已发送，等待对方处理");
            }
            existing.setStatus(STATUS_PENDING);
            existing.setApplyMessage(StringUtils.hasText(request.getMessage()) ? request.getMessage() : "");
            existing.setUpdateTime(now);
            friendRequestMapper.updateById(existing);
            publishFriendRequest(existing, fromUserId, toUser);
            return;
        }

        FriendRequest requestEntity = new FriendRequest();
        requestEntity.setFromUserId(fromUserId);
        requestEntity.setToUserId(toUserId);
        requestEntity.setApplyMessage(StringUtils.hasText(request.getMessage()) ? request.getMessage() : "");
        requestEntity.setStatus(STATUS_PENDING);
        requestEntity.setCreateTime(now);
        requestEntity.setUpdateTime(now);
        friendRequestMapper.insert(requestEntity);
        publishFriendRequest(requestEntity, fromUserId, toUser);
    }

    @Override
    public List<FriendRequestVO> listRequests(Long userId, String type) {
        boolean outgoing = "outgoing".equalsIgnoreCase(type);
        LambdaQueryWrapper<FriendRequest> wrapper = new LambdaQueryWrapper<FriendRequest>()
                .eq(outgoing ? FriendRequest::getFromUserId : FriendRequest::getToUserId, userId)
                .orderByDesc(FriendRequest::getCreateTime);
        List<FriendRequest> requests = friendRequestMapper.selectList(wrapper);
        if (requests.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = requests.stream()
                .flatMap(request -> java.util.stream.Stream.of(request.getFromUserId(), request.getToUserId()))
                .collect(Collectors.toSet());
        Map<Long, User> users = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return requests.stream()
                .map(request -> toVO(request, users.get(request.getFromUserId()), users.get(request.getToUserId())))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long userId, Long requestId) {
        LocalDateTime now = LocalDateTime.now();
        int updated = friendRequestMapper.accept(requestId, userId, now);
        if (updated == 0) {
            throw new BizException(ErrorCode.CONFLICT, "申请不存在或已处理");
        }
        FriendRequest request = friendRequestMapper.selectById(requestId);
        if (request == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申请不存在");
        }
        friendshipMapper.insertIgnore(IdWorker.getId(), userId, request.getFromUserId(), "", now);
        friendshipMapper.insertIgnore(IdWorker.getId(), request.getFromUserId(), userId, "", now);
        conversationService.getOrCreateSingle(userId, request.getFromUserId());
    }

    @Override
    public void reject(Long userId, Long requestId) {
        int updated = friendRequestMapper.reject(requestId, userId, LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(ErrorCode.CONFLICT, "申请不存在或已处理");
        }
    }

    @Override
    public List<FriendVO> listFriends(Long userId) {
        List<Friendship> friendships = friendshipMapper.selectList(
                new LambdaQueryWrapper<Friendship>().eq(Friendship::getUserId, userId));
        if (friendships.isEmpty()) {
            return List.of();
        }
        Set<Long> friendIds = friendships.stream()
                .map(Friendship::getFriendId)
                .collect(Collectors.toSet());
        Map<Long, User> users = userService.listByIds(friendIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        return friendships.stream()
                .map(friendship -> toVO(friendship, users.get(friendship.getFriendId())))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(FriendVO::getNickname,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    @Override
    public List<Long> listFriendIds(Long userId) {
        return friendshipMapper.selectFriendIds(userId);
    }

    @Override
    public boolean areFriends(Long userId, Long otherUserId) {
        if (userId == null || otherUserId == null) {
            return false;
        }
        return friendshipMapper.selectCount(new LambdaQueryWrapper<Friendship>()
                .eq(Friendship::getUserId, userId)
                .eq(Friendship::getFriendId, otherUserId)) > 0;
    }

    private void publishFriendRequest(FriendRequest request, Long fromUserId, User toUser) {
        User fromUser = userService.getById(fromUserId);
        eventPublisher.publishFriendRequest(toUser.getId(), toVO(request, fromUser, toUser));
    }

    private FriendRequestVO toVO(FriendRequest request, User from, User to) {
        FriendRequestVO vo = BeanUtils.toBean(request, FriendRequestVO.class);
        vo.setFromUser(from == null ? null : BeanUtils.toBean(from, UserVO.class));
        vo.setToUser(to == null ? null : BeanUtils.toBean(to, UserVO.class));
        return vo;
    }

    private FriendVO toVO(Friendship friendship, User user) {
        if (user == null) {
            return null;
        }
        FriendVO vo = new FriendVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatarFileId(user.getAvatarFileId());
        vo.setSignature(user.getSignature());
        vo.setRemark(friendship.getRemark());
        return vo;
    }
}
