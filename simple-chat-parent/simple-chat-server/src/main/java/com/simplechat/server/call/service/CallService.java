package com.simplechat.server.call.service;

import com.simplechat.server.call.dto.StartCallRequest;
import com.simplechat.server.call.vo.CallVO;

/**
 * 一对一视频通话服务。
 */
public interface CallService {

    /**
     * 发起通话。
     *
     * @param callerId 主叫用户 ID
     * @param request  发起请求
     * @return 通话信息
     */
    CallVO startCall(Long callerId, StartCallRequest request);

    /**
     * 被叫接听。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 通话信息
     */
    CallVO accept(Long userId, Long callId);

    /**
     * 被叫拒接。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 通话信息
     */
    CallVO reject(Long userId, Long callId);

    /**
     * 主叫在响铃期间取消。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 通话信息
     */
    CallVO cancel(Long userId, Long callId);

    /**
     * 通话中任一方挂断。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 通话信息
     */
    CallVO end(Long userId, Long callId);

    /**
     * 查询通话信息，仅主叫或被叫可查。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 通话信息
     */
    CallVO getCall(Long userId, Long callId);
}
