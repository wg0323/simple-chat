package com.simplechat.server.ws.stream;

import com.simplechat.server.ws.dto.StreamEvent;
import com.simplechat.server.ws.protocol.WsProtocol;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.AutoClaimResult;
import org.redisson.api.RStream;
import org.redisson.api.RedissonClient;
import org.redisson.api.StreamMessageId;
import org.redisson.client.codec.StringCodec;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * XAUTOCLAIM 接管：把空闲超过阈值的挂起事件转给当前实例。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StreamClaimer {

    private static final int CLAIM_BATCH = 100;

    private final RedissonClient redissonClient;

    /**
     * 接管空闲超过阈值的挂起事件。
     *
     * @param streamKey     Stream key
     * @param group         consumer group
     * @param consumer      当前消费者名
     * @param minIdleMillis 最小空闲毫秒数
     * @return 被接管的事件，失败时返回空列表
     */
    public List<StreamEvent> claim(String streamKey, String group, String consumer, long minIdleMillis) {
        try {
            RStream<String, String> stream = redissonClient.getStream(streamKey, StringCodec.INSTANCE);
            AutoClaimResult<String, String> result = stream.autoClaim(group, consumer, minIdleMillis,
                    TimeUnit.MILLISECONDS, StreamMessageId.MIN, CLAIM_BATCH);
            List<StreamEvent> events = new ArrayList<>();
            for (Map.Entry<StreamMessageId, Map<String, String>> entry : result.getMessages().entrySet()) {
                String payload = entry.getValue().get(WsProtocol.STREAM_FIELD);
                if (payload != null) {
                    events.add(new StreamEvent(entry.getKey().toString(), payload));
                }
            }
            return events;
        } catch (RuntimeException e) {
            log.warn("XAUTOCLAIM 失败: stream={}, group={}", streamKey, group, e);
            return List.of();
        }
    }
}
