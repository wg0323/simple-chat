package com.simplechat.server.friend.service;

import com.simplechat.server.friend.dto.SendFriendRequestRequest;
import com.simplechat.server.friend.vo.FriendRequestVO;
import com.simplechat.server.friend.vo.FriendVO;
import com.simplechat.server.user.vo.UserVO;

import java.util.List;

/**
 * 好友服务。
 */
public interface FriendService {

    List<UserVO> search(Long currentUserId, String keyword);

    void sendRequest(Long fromUserId, SendFriendRequestRequest request);

    List<FriendRequestVO> listRequests(Long userId, String type);

    void accept(Long userId, Long requestId);

    void reject(Long userId, Long requestId);

    List<FriendVO> listFriends(Long userId);

    List<Long> listFriendIds(Long userId);

    boolean areFriends(Long userId, Long otherUserId);
}
