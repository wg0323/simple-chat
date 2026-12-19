package com.simplechat.server.user.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.common.util.BeanUtils;
import com.simplechat.server.friend.dto.FriendRelationResult;
import com.simplechat.server.friend.service.FriendRelationService;
import com.simplechat.server.media.service.MediaService;
import com.simplechat.server.user.dto.UpdateProfileRequest;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.mapper.UserMapper;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserProfileVO;
import com.simplechat.server.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 用户服务实现。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final MediaService mediaService;
    private final FriendRelationService friendRelationService;

    @Override
    public User getByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        return lambdaQuery().eq(User::getUsername, username).one();
    }

    @Override
    public List<UserVO> search(Long currentUserId, String keyword) {
        String normalized = keyword == null ? "" : keyword.trim().replace("%", "").replace("_", "");
        if (!StringUtils.hasText(normalized)) {
            return List.of();
        }
        return lambdaQuery()
                .ne(User::getId, currentUserId)
                .eq(User::getStatus, 0)
                .eq(User::getIsDeleted, 0)
                .and(wrapper -> wrapper
                        .likeRight(User::getUsername, normalized)
                        .or()
                        .eq(User::getPhone, normalized))
                .orderByAsc(User::getUsername)
                .last("LIMIT 20")
                .list()
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public int resetFriendQrVersion(Long userId) {
        return baseMapper.incrementFriendQrVersion(userId);
    }

    @Override
    public UserVO getProfile(Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return toVO(user);
    }

    @Override
    public UserProfileVO getProfile(Long currentUserId, Long userId) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        UserProfileVO vo = BeanUtils.toBean(user, UserProfileVO.class);
        FriendRelationResult relation = friendRelationService.resolve(currentUserId, userId);
        vo.setRelation(relation.getRelation());
        vo.setPendingRequestId(relation.getPendingRequestId());
        return vo;
    }

    @Override
    public UserVO updateProfile(Long userId, UpdateProfileRequest request) {
        User user = getById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if (request.getNickname() != null) {
            if (!StringUtils.hasText(request.getNickname())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "昵称不能为空");
            }
            user.setNickname(request.getNickname().trim());
        }
        if (request.getSignature() != null) {
            user.setSignature(request.getSignature());
        }
        if (request.getAvatarFileId() != null) {
            if (!mediaService.existsOwned(request.getAvatarFileId(), userId)) {
                throw new BizException(ErrorCode.FORBIDDEN, "头像文件不存在或不属于当前用户");
            }
            user.setAvatarFileId(request.getAvatarFileId());
        }
        updateById(user);
        return toVO(user);
    }

    private UserVO toVO(User user) {
        return BeanUtils.toBean(user, UserVO.class);
    }
}
