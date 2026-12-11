package com.simplechat.server.ws.registry;

import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 本机连接注册表：userId → connId → Channel，支持同一用户多端。
 */
@Component
public class ChannelRegistry {

    private final ConcurrentMap<Long, ConcurrentMap<String, Channel>> channels = new ConcurrentHashMap<>();

    /**
     * 注册连接。
     *
     * @param userId  用户 ID
     * @param connId  连接 ID
     * @param channel Netty 连接
     */
    public void register(Long userId, String connId, Channel channel) {
        channels.computeIfAbsent(userId, key -> new ConcurrentHashMap<>()).put(connId, channel);
    }

    /**
     * 注销连接；该用户在本机已无连接时移除用户条目。
     *
     * @param userId 用户 ID
     * @param connId 连接 ID
     */
    public void unregister(Long userId, String connId) {
        ConcurrentMap<String, Channel> userChannels = channels.get(userId);
        if (userChannels == null) {
            return;
        }
        userChannels.remove(connId);
        if (userChannels.isEmpty()) {
            channels.remove(userId, userChannels);
        }
    }

    /**
     * 用户在本机是否还有连接。
     *
     * @param userId 用户 ID
     * @return true 表示本机仍有该用户连接
     */
    public boolean hasConnection(Long userId) {
        Map<String, Channel> userChannels = channels.get(userId);
        return userChannels != null && !userChannels.isEmpty();
    }

    /**
     * 向用户的本机全部连接推送已序列化的帧。
     *
     * @param userId 用户 ID
     * @param frame  JSON 文本帧
     */
    public void send(Long userId, String frame) {
        Map<String, Channel> userChannels = channels.get(userId);
        if (userChannels == null) {
            return;
        }
        userChannels.values().forEach(channel -> {
            if (channel.isActive()) {
                channel.writeAndFlush(new TextWebSocketFrame(frame));
            }
        });
    }

    /**
     * 本机在线用户数，用于运行状态观测。
     *
     * @return 本机用户数
     */
    public int localUserCount() {
        return channels.size();
    }
}
