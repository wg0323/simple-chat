package com.simplechat.server.ws.stream;

import com.simplechat.server.ws.dto.StreamEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.ByteRecord;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Streams 故障接管集成测试：消费者读取后不 ACK，另一实例用 XAUTOCLAIM 接管。
 */
@SpringBootTest(properties = {
        "simple-chat.ws.port=0",
        "simple-chat.ws.instance-id=test-claim",
        "simple-chat.ws.stream-key=im:dispatch:test-claim-${random.uuid}"
})
class StreamDispatchFailoverTest {

    private static final String EVENT_FIELD = "event";

    @Autowired
    private RedisConnectionFactory connectionFactory;

    @Autowired
    private StreamClaimer streamClaimer;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void should_takeOverPendingEvent_when_consumerStoppedWithoutAck() {
        String streamKey = "im:dispatch:test:" + UUID.randomUUID();
        String group = "gw-test";
        String payload = "{\"type\":\"message.new\",\"conversationId\":\"1\",\"data\":{}}";
        byte[] key = streamKey.getBytes(StandardCharsets.UTF_8);
        try (RedisConnection connection = connectionFactory.getConnection()) {
            connection.streamCommands().xGroupCreate(key, group, ReadOffset.from("0-0"), true);
            connection.streamCommands().xAdd(key,
                    Map.of(EVENT_FIELD.getBytes(StandardCharsets.UTF_8), payload.getBytes(StandardCharsets.UTF_8)));
            List<ByteRecord> records = connection.streamCommands().xReadGroup(
                    Consumer.from(group, "node-1"),
                    StreamReadOptions.empty().count(10).block(Duration.ofSeconds(1)),
                    StreamOffset.create(key, ReadOffset.lastConsumed()));
            assertEquals(1, records.size());
        }

        List<StreamEvent> claimed = streamClaimer.claim(streamKey, group, "node-2", 0L);

        assertEquals(1, claimed.size());
        assertEquals(payload, claimed.get(0).getPayload());

        stringRedisTemplate.delete(streamKey);
    }
}
