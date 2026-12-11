package com.simplechat.server.ws.netty;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.ws.config.WsProperties;
import com.simplechat.server.ws.presence.PresenceStore;
import com.simplechat.server.ws.protocol.WsPacket;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsSessionService;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * WS 帧处理：握手完成后注册会话，处理 ping，空闲超时断开。
 */
@Slf4j
@RequiredArgsConstructor
public class WsFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final WsProperties properties;
    private final WsSessionService sessionService;
    private final PresenceStore presenceStore;
    private final ObjectMapper objectMapper;

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) throws Exception {
        if (event instanceof WebSocketServerProtocolHandler.HandshakeComplete) {
            Long userId = ctx.channel().attr(ChannelAttributes.USER_ID).get();
            if (userId == null) {
                sendError(ctx, ErrorCode.UNAUTHORIZED, "连接未通过鉴权");
                ctx.close();
                return;
            }
            sessionService.connect(ctx.channel(), userId);
            return;
        }
        if (event instanceof IdleStateEvent) {
            log.info("WS 读空闲超时，关闭连接: connId={}", ctx.channel().id().asShortText());
            ctx.close();
            return;
        }
        super.userEventTriggered(ctx, event);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        Long userId = ctx.channel().attr(ChannelAttributes.USER_ID).get();
        if (userId == null) {
            sendError(ctx, ErrorCode.UNAUTHORIZED, "连接未通过鉴权");
            ctx.close();
            return;
        }
        JsonNode node;
        try {
            node = objectMapper.readTree(frame.text());
        } catch (JsonProcessingException e) {
            sendError(ctx, ErrorCode.PARAM_INVALID, "帧不是合法 JSON");
            return;
        }
        String type = node.path("type").asText("");
        if (!WsProtocol.TYPE_PING.equals(type)) {
            sendError(ctx, ErrorCode.PARAM_INVALID, "不支持的帧类型: " + type);
            return;
        }
        presenceStore.refresh(userId, instanceMember(ctx));
        send(ctx, new WsPacket(WsProtocol.TYPE_PONG, Map.of("serverTime", LocalDateTime.now())));
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        sessionService.disconnect(ctx.channel());
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.warn("WS 连接异常: connId={}", ctx.channel().id().asShortText(), cause);
        ctx.close();
    }

    private String instanceMember(ChannelHandlerContext ctx) {
        return properties.getInstanceId() + ":" + ctx.channel().id().asShortText();
    }

    private void sendError(ChannelHandlerContext ctx, ErrorCode errorCode, String message) {
        send(ctx, new WsPacket(WsProtocol.TYPE_ERROR,
                Map.of("code", errorCode.getCode(), "message", message)));
    }

    private void send(ChannelHandlerContext ctx, WsPacket packet) {
        try {
            ctx.writeAndFlush(new TextWebSocketFrame(objectMapper.writeValueAsString(packet)));
        } catch (JsonProcessingException e) {
            log.error("WS 帧序列化失败: type={}", packet.getType(), e);
        }
    }
}
