package com.simplechat.server.ws;

import com.example.auth.core.model.AuthTokens;
import com.example.auth.core.session.SessionService;
import com.example.auth.web.security.AccessTokenDecoder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.ws.netty.NettyWsServer;
import com.simplechat.server.ws.service.WsEventPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.LocalDateTime;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WS 网关集成测试：两个客户端经 Streams 跨连接收到 message.new，并验证 ping/pong。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "simple-chat.ws.port=0",
        "simple-chat.ws.instance-id=ws-test",
        "simple-chat.ws.stream-key=im:dispatch:ws-test-${random.uuid}"
})
class WsGatewayIntegrationTest {

    private static final long FRAME_TIMEOUT_SECONDS = 10L;

    @Autowired
    private NettyWsServer wsServer;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private AccessTokenDecoder accessTokenDecoder;

    @Autowired
    private UserService userService;

    @Autowired
    private ConversationService conversationService;

    @Autowired
    private WsEventPublisher eventPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void should_receiveMessageAndPong_when_twoUsersConnected() throws Exception {
        User alice = userService.getByUsername("alice");
        User bobby = userService.getByUsername("bobby");
        assertNotNull(alice, "缺少测试账号 alice");
        assertNotNull(bobby, "缺少测试账号 bobby");
        Conversation conversation = conversationService.getOrCreateSingle(alice.getId(), bobby.getId());

        WsClient aliceClient = connect(alice.getId());
        WsClient bobbyClient = connect(bobby.getId());
        try {
            assertNotNull(aliceClient.awaitFrame("ready"), "alice 未收到 ready");
            assertNotNull(bobbyClient.awaitFrame("ready"), "bobby 未收到 ready");

            aliceClient.send("{\"type\":\"ping\"}");
            assertNotNull(aliceClient.awaitFrame("pong"), "alice 未收到 pong");

            MessageVO message = new MessageVO();
            message.setId(1L);
            message.setConversationId(conversation.getId());
            message.setSeq(1L);
            message.setSenderId(alice.getId());
            message.setType(1);
            message.setContent("{\"text\":\"hi\"}");
            message.setClientMsgId("ws-integration-test");
            message.setCreateTime(LocalDateTime.now());
            eventPublisher.publishMessageNew(message);

            JsonNode frame = bobbyClient.awaitFrame("message.new");
            assertNotNull(frame, "bobby 未收到 message.new");
            assertEquals(conversation.getId().toString(),
                    frame.path("data").path("conversationId").asText());
            assertEquals("1", frame.path("data").path("message").path("id").asText());
            assertEquals(alice.getId().toString(),
                    frame.path("data").path("message").path("senderId").asText());
        } finally {
            aliceClient.close();
            bobbyClient.close();
        }
    }

    @Test
    void should_rejectHandshake_when_tokenMissing() {
        CompletableFuture<WebSocket> future = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .buildAsync(wsUri(), new FrameListener(new LinkedBlockingQueue<>()));

        assertThrows(ExecutionException.class, () -> future.get(FRAME_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    }

    @Test
    void should_rejectHandshake_when_tokenInvalid() {
        CompletableFuture<WebSocket> future = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .header("Authorization", "Bearer invalid-token")
                .buildAsync(wsUri(), new FrameListener(new LinkedBlockingQueue<>()));

        assertThrows(ExecutionException.class, () -> future.get(FRAME_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    }

    @Test
    void should_rejectHandshake_when_sessionRevoked() throws Exception {
        User alice = userService.getByUsername("alice");
        assertNotNull(alice, "缺少测试账号 alice");
        AuthTokens tokens = sessionService.login(alice.getId(), "app", "ws-revoke-device",
                "127.0.0.1", "ws-test");
        String familyId = accessTokenDecoder.decode(tokens.accessToken()).getClaimAsString("sid");
        sessionService.logout(familyId, null, "app", "127.0.0.1", "ws-test");

        CompletableFuture<WebSocket> future = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .header("Authorization", "Bearer " + tokens.accessToken())
                .buildAsync(wsUri(), new FrameListener(new LinkedBlockingQueue<>()));

        assertThrows(ExecutionException.class, () -> future.get(FRAME_TIMEOUT_SECONDS, TimeUnit.SECONDS));
    }

    private URI wsUri() {
        return URI.create("ws://127.0.0.1:" + wsServer.port() + "/ws");
    }

    private WsClient connect(Long userId) throws Exception {
        String token = sessionService.login(userId, "app", "ws-test-device", "127.0.0.1", "ws-test")
                .accessToken();
        BlockingQueue<String> frames = new LinkedBlockingQueue<>();
        WebSocket socket = HttpClient.newHttpClient()
                .newWebSocketBuilder()
                .header("Authorization", "Bearer " + token)
                .buildAsync(URI.create("ws://127.0.0.1:" + wsServer.port() + "/ws"),
                        new FrameListener(frames))
                .get(FRAME_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return new WsClient(socket, frames, objectMapper);
    }

    private static final class WsClient {

        private final WebSocket socket;
        private final BlockingQueue<String> frames;
        private final ObjectMapper objectMapper;

        private WsClient(WebSocket socket, BlockingQueue<String> frames, ObjectMapper objectMapper) {
            this.socket = socket;
            this.frames = frames;
            this.objectMapper = objectMapper;
        }

        private void send(String text) {
            socket.sendText(text, true).join();
        }

        private JsonNode awaitFrame(String type) throws Exception {
            long deadline = System.currentTimeMillis() + FRAME_TIMEOUT_SECONDS * 1000;
            while (System.currentTimeMillis() < deadline) {
                String text = frames.poll(200, TimeUnit.MILLISECONDS);
                if (!StringUtils.hasText(text)) {
                    continue;
                }
                JsonNode frame = objectMapper.readTree(text);
                if (type.equals(frame.path("type").asText())) {
                    return frame;
                }
            }
            return null;
        }

        private void close() {
            try {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(3, TimeUnit.SECONDS);
            } catch (Exception e) {
                socket.abort();
            }
        }
    }

    private static final class FrameListener implements WebSocket.Listener {

        private final BlockingQueue<String> frames;
        private final StringBuilder buffer = new StringBuilder();

        private FrameListener(BlockingQueue<String> frames) {
            this.frames = frames;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                frames.add(buffer.toString());
                buffer.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            webSocket.abort();
        }
    }
}
