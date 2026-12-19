package com.simplechat.server.ws.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.friend.vo.FriendRequestVO;
import com.simplechat.server.ws.config.WsProperties;
import com.simplechat.server.ws.dto.DispatchEvent;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

/**
 * 投递事件发布实现：XADD 到 im:dispatch，事务中延迟到提交后执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WsEventPublisherImpl implements WsEventPublisher {

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final WsProperties properties;

    @Override
    public void publishMessageNew(MessageVO message) {
        DispatchEvent event = new DispatchEvent();
        event.setType(WsProtocol.TYPE_MESSAGE_NEW);
        event.setConversationId(message.getConversationId());
        event.setData(objectMapper.valueToTree(Map.of(
                "conversationId", message.getConversationId(),
                "message", message)));
        publishAfterCommit(event);
    }

    @Override
    public void publishConversationChanged(Long conversationId, String action, Collection<Long> userIds) {
        DispatchEvent event = new DispatchEvent();
        event.setType(WsProtocol.TYPE_CONVERSATION_CHANGED);
        event.setConversationId(conversationId);
        event.setAction(action);
        event.setUserIds(new ArrayList<>(userIds));
        event.setData(objectMapper.valueToTree(Map.of(
                "conversationId", conversationId,
                "action", action)));
        publishAfterCommit(event);
    }

    @Override
    public void publishFriendRequest(Long toUserId, FriendRequestVO request) {
        DispatchEvent event = new DispatchEvent();
        event.setType(WsProtocol.TYPE_FRIEND_REQUEST);
        event.setUserId(toUserId);
        event.setData(objectMapper.valueToTree(Map.of("request", request)));
        publishAfterCommit(event);
    }

    @Override
    public void publishCallEvent(Long userId, String type, Object data) {
        DispatchEvent event = new DispatchEvent();
        event.setType(type);
        event.setUserId(userId);
        event.setData(objectMapper.valueToTree(data));
        publishAfterCommit(event);
    }

    private void publishAfterCommit(DispatchEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
            return;
        }
        send(event);
    }

    private void send(DispatchEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            stringRedisTemplate.opsForStream().add(
                    StreamRecords.string(Map.of(WsProtocol.STREAM_FIELD, payload))
                            .withStreamKey(properties.getStreamKey()),
                    XAddOptions.maxlen(properties.getStreamMaxlen()).approximateTrimming(true));
        } catch (JsonProcessingException e) {
            log.error("投递事件序列化失败: type={}", event.getType(), e);
        } catch (RuntimeException e) {
            log.error("投递事件写入 Redis 失败: type={}, conversationId={}",
                    event.getType(), event.getConversationId(), e);
        }
    }
}
