package com.simplechat.server.friend.service;

import com.simplechat.server.friend.vo.FriendQrCodeVO;
import com.simplechat.server.friend.vo.FriendQrProfileVO;

/**
 * 好友二维码服务。
 */
public interface FriendQrService {

    FriendQrCodeVO generateCode(Long userId);

    FriendQrProfileVO resolve(Long currentUserId, String token);

    void resetCode(Long userId);
}
