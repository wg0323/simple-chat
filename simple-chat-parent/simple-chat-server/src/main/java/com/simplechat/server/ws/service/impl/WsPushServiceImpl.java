package com.simplechat.server.ws.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.ws.protocol.WsPacket;
import com.simplechat.server.ws.registry.ChannelRegistry;
import com.simplechat.server.ws.service.WsPushService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 本机推送服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WsPushServiceImpl implements WsPushService {

    private final ChannelRegistry channelRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public void push(Long userId, WsPacket packet) {
        pushAll(List.of(userId), packet);
    }

    @Override
    public void pushAll(Collection<Long> userIds, WsPacket packet) {
        if (userIds.isEmpty()) {
            return;
        }
        String frame;
        try {
            frame = objectMapper.writeValueAsString(packet);
        } catch (JsonProcessingException e) {
            log.error("WS 帧序列化失败: type={}", packet.getType(), e);
            return;
        }
        userIds.forEach(userId -> channelRegistry.send(userId, frame));
    }
}
