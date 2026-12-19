package com.simplechat.server.call.service;

import com.simplechat.server.call.vo.CallTokenVO;

/**
 * LiveKit 房间访问令牌服务。
 */
public interface CallTokenService {

    /**
     * 为通话参与方签发加入房间的短期令牌。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 令牌信息
     */
    CallTokenVO createToken(Long userId, Long callId);
}
