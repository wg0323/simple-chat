package com.simplechat.server.ws.service;

import com.simplechat.server.ws.protocol.WsPacket;

import java.util.Collection;

/**
 * 本机推送服务：把帧写给指定用户在本机的连接，不在本机的用户直接跳过。
 */
public interface WsPushService {

    /**
     * 推送给单个用户在本机的全部连接。
     *
     * @param userId 用户 ID
     * @param packet 下发帧
     */
    void push(Long userId, WsPacket packet);

    /**
     * 批量推送给多个用户，帧只序列化一次。
     *
     * @param userIds 用户 ID 集合
     * @param packet  下发帧
     */
    void pushAll(Collection<Long> userIds, WsPacket packet);
}
