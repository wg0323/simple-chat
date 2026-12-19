package com.simplechat.server.user.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.simplechat.server.user.dto.UpdateProfileRequest;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.vo.UserProfileVO;
import com.simplechat.server.user.vo.UserVO;

import java.util.List;

/**
 * 用户服务。
 */
public interface UserService extends IService<User> {

    User getByUsername(String username);

    UserVO getProfile(Long userId);

    UserProfileVO getProfile(Long currentUserId, Long userId);

    UserVO updateProfile(Long userId, UpdateProfileRequest request);

    List<UserVO> search(Long currentUserId, String keyword);

    int resetFriendQrVersion(Long userId);
}
