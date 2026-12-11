package com.simplechat.server.ws.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.chat.entity.ConversationMember;
import com.simplechat.server.chat.mapper.ConversationMemberMapper;
import com.simplechat.server.ws.config.WsProperties;
import com.simplechat.server.ws.netty.ChannelAttributes;
import com.simplechat.server.ws.presence.PresenceStore;
import com.simplechat.server.ws.protocol.WsPacket;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.registry.ChannelRegistry;
import com.simplechat.server.ws.registry.LocalSubscriptionRegistry;
import com.simplechat.server.ws.service.WsSessionService;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * WS 会话生命周期实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WsSessionServiceImpl implements WsSessionService {

    private final ChannelRegistry channelRegistry;
    private final LocalSubscriptionRegistry subscriptionRegistry;
    private final PresenceStore presenceStore;
    private final ConversationMemberMapper conversationMemberMapper;
    private final WsProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    public void connect(Channel channel, Long userId) {
        String connId = channel.id().asShortText();
        channelRegistry.register(userId, connId, channel);
        subscriptionRegistry.addUser(userId, loadConversationIds(userId));
        presenceStore.online(userId, instanceMember(connId));
        write(channel, new WsPacket(WsProtocol.TYPE_READY,
                Map.of("userId", userId, "serverTime", LocalDateTime.now())));
        log.info("WS 连接建立: userId={}, connId={}, instance={}",
                userId, connId, properties.getInstanceId());
    }

    @Override
    public void disconnect(Channel channel) {
        Long userId = channel.attr(ChannelAttributes.USER_ID).get();
        if (userId == null) {
            return;
        }
        String connId = channel.id().asShortText();
        channelRegistry.unregister(userId, connId);
        presenceStore.offline(userId, instanceMember(connId));
        if (!channelRegistry.hasConnection(userId)) {
            subscriptionRegistry.removeUser(userId);
        }
        log.info("WS 连接断开: userId={}, connId={}, instance={}",
                userId, connId, properties.getInstanceId());
    }

    private List<Long> loadConversationIds(Long userId) {
        return conversationMemberMapper.selectList(new LambdaQueryWrapper<ConversationMember>()
                        .eq(ConversationMember::getUserId, userId))
                .stream()
                .map(ConversationMember::getConversationId)
                .toList();
    }

    private String instanceMember(String connId) {
        return properties.getInstanceId() + ":" + connId;
    }

    private void write(Channel channel, WsPacket packet) {
        try {
            channel.writeAndFlush(new TextWebSocketFrame(objectMapper.writeValueAsString(packet)));
        } catch (JsonProcessingException e) {
            log.error("WS 帧序列化失败: type={}", packet.getType(), e);
        }
    }
}
