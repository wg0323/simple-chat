package com.simplechat.server.ws.service;

import io.netty.channel.Channel;

/**
 * WS 会话生命周期：连接建立时加载订阅、注册在线状态并下发 ready。
 */
public interface WsSessionService {

    /**
     * 鉴权成功后注册连接。
     *
     * @param channel Netty 连接
     * @param userId  用户 ID
     */
    void connect(Channel channel, Long userId);

    /**
     * 连接断开时清理注册表、订阅与在线状态。
     *
     * @param channel Netty 连接
     */
    void disconnect(Channel channel);
}
