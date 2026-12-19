package com.simplechat.server.ws.stream;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.ws.config.WsProperties;
import com.simplechat.server.ws.dto.DispatchEvent;
import com.simplechat.server.ws.dto.StreamEvent;
import com.simplechat.server.ws.protocol.WsPacket;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.registry.LocalSubscriptionRegistry;
import com.simplechat.server.ws.service.WsPushService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RStream;
import org.redisson.api.RedissonClient;
import org.redisson.api.StreamMessageId;
import org.redisson.api.stream.StreamCreateGroupArgs;
import org.redisson.api.stream.StreamReadGroupArgs;
import org.redisson.client.codec.StringCodec;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 投递事件消费者：每个网关实例独立 consumer group，XREADGROUP 后本地投递并 XACK，
 * 崩溃后由 XAUTOCLAIM 接管 PEL。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StreamDispatchConsumer implements SmartLifecycle {

    private static final int BATCH_SIZE = 100;
    private static final Duration READ_BLOCK = Duration.ofSeconds(1);
    private static final long CLAIM_INTERVAL_MILLIS = 15_000L;
    private static final long RETRY_SLEEP_MILLIS = 1000L;

    private final RedissonClient redissonClient;
    private final WsProperties properties;
    private final ObjectMapper objectMapper;
    private final LocalSubscriptionRegistry subscriptionRegistry;
    private final WsPushService wsPushService;
    private final StreamClaimer streamClaimer;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private ThreadPoolExecutor executor;
    private volatile long lastClaimAt;

    @Override
    public void start() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        executor = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(), task -> {
                    Thread thread = new Thread(task, "ws-stream-" + properties.getInstanceId());
                    thread.setDaemon(true);
                    return thread;
                });
        executor.execute(this::consumeLoop);
        log.info("Stream 消费已启动: stream={}, group={}", properties.getStreamKey(), group());
    }

    @Override
    public void stop() {
        running.set(false);
        if (executor != null) {
            executor.shutdownNow();
        }
        log.info("Stream 消费已停止: group={}", group());
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    private void consumeLoop() {
        ensureGroup();
        while (running.get()) {
            try {
                Map<StreamMessageId, Map<String, String>> messages = stream().readGroup(
                        group(), properties.getInstanceId(),
                        StreamReadGroupArgs.neverDelivered().count(BATCH_SIZE).timeout(READ_BLOCK));
                messages.forEach(this::handle);
            } catch (RuntimeException e) {
                if (!running.get()) {
                    return;
                }
                log.warn("XREADGROUP 失败，1 秒后重试: group={}", group(), e);
                ensureGroup();
                sleepQuietly();
            }
            claimIfNeeded();
        }
    }

    private void handle(StreamMessageId recordId, Map<String, String> value) {
        try {
            String payload = value.get(WsProtocol.STREAM_FIELD);
            if (payload != null) {
                dispatch(payload);
            }
            stream().ack(group(), recordId);
        } catch (RuntimeException e) {
            log.warn("事件处理失败，保留在 PEL 等待接管: id={}", recordId, e);
        }
    }

    private void dispatch(String payload) {
        DispatchEvent event;
        try {
            event = objectMapper.readValue(payload, DispatchEvent.class);
        } catch (Exception e) {
            log.warn("投递事件解析失败，已丢弃: {}", payload, e);
            return;
        }
        if (WsProtocol.TYPE_MESSAGE_NEW.equals(event.getType())) {
            dispatchMessage(event);
            return;
        }
        if (WsProtocol.TYPE_CONVERSATION_CHANGED.equals(event.getType())) {
            dispatchConversationChanged(event);
            return;
        }
        if (WsProtocol.TYPE_FRIEND_REQUEST.equals(event.getType())) {
            wsPushService.push(event.getUserId(),
                    new WsPacket(WsProtocol.TYPE_FRIEND_REQUEST, event.getData()));
            return;
        }
        if (event.getType() != null && event.getType().startsWith(WsProtocol.CALL_EVENT_PREFIX)) {
            wsPushService.push(event.getUserId(), new WsPacket(event.getType(), event.getData()));
            return;
        }
        log.debug("忽略未知投递事件类型: {}", event.getType());
    }

    private void dispatchMessage(DispatchEvent event) {
        Set<Long> userIds = subscriptionRegistry.usersOf(event.getConversationId());
        if (userIds.isEmpty()) {
            return;
        }
        wsPushService.pushAll(userIds, new WsPacket(WsProtocol.TYPE_MESSAGE_NEW, event.getData()));
    }

    private void dispatchConversationChanged(DispatchEvent event) {
        if (event.getUserIds() == null || event.getUserIds().isEmpty()) {
            return;
        }
        boolean added = !WsProtocol.ACTION_REMOVED.equals(event.getAction());
        for (Long userId : event.getUserIds()) {
            if (added) {
                subscriptionRegistry.addMember(event.getConversationId(), userId);
            } else {
                subscriptionRegistry.removeMember(event.getConversationId(), userId);
            }
            wsPushService.push(userId, new WsPacket(WsProtocol.TYPE_CONVERSATION_CHANGED, event.getData()));
        }
    }

    private void claimIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastClaimAt < CLAIM_INTERVAL_MILLIS) {
            return;
        }
        lastClaimAt = now;
        List<StreamEvent> claimed = streamClaimer.claim(properties.getStreamKey(), group(),
                properties.getInstanceId(), properties.getClaimIdleSeconds() * 1000L);
        for (StreamEvent event : claimed) {
            try {
                dispatch(event.getPayload());
                stream().ack(group(), parseId(event.getId()));
            } catch (RuntimeException e) {
                log.warn("接管事件处理失败，保留在 PEL: id={}", event.getId(), e);
            }
        }
        if (!claimed.isEmpty()) {
            log.info("XAUTOCLAIM 接管 {} 条挂起事件: group={}", claimed.size(), group());
        }
    }

    private void ensureGroup() {
        try {
            stream().createGroup(StreamCreateGroupArgs.name(group())
                    .id(StreamMessageId.NEWEST)
                    .makeStream());
        } catch (RuntimeException e) {
            log.debug("consumer group 已存在: {}", group());
        }
    }

    private RStream<String, String> stream() {
        return redissonClient.getStream(properties.getStreamKey(), StringCodec.INSTANCE);
    }

    private StreamMessageId parseId(String id) {
        String[] parts = id.split("-");
        long sequence = parts.length > 1 ? Long.parseLong(parts[1]) : 0L;
        return new StreamMessageId(Long.parseLong(parts[0]), sequence);
    }

    private String group() {
        return "gw-" + properties.getInstanceId();
    }

    private void sleepQuietly() {
        try {
            Thread.sleep(RETRY_SLEEP_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
