package com.simplechat.server.ws.netty;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.common.response.Result;
import com.simplechat.framework.security.AuthUser;
import com.simplechat.framework.security.JwtTokenProvider;
import com.simplechat.framework.security.TokenBlacklistService;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.util.ReferenceCountUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

/**
 * 握手鉴权：校验 Authorization: Bearer，失败直接返回 401 并断开。
 */
@Slf4j
@RequiredArgsConstructor
public class WsAuthHandler extends ChannelInboundHandlerAdapter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final ObjectMapper objectMapper;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (!(msg instanceof FullHttpRequest request)) {
            ctx.fireChannelRead(msg);
            return;
        }
        String header = request.headers().get(HttpHeaderNames.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            reject(ctx, request, "缺少 Authorization 头");
            return;
        }
        try {
            AuthUser user = jwtTokenProvider.parse(header.substring(BEARER_PREFIX.length()));
            if (tokenBlacklistService.isBlacklisted(user.jti())) {
                reject(ctx, request, "令牌已失效");
                return;
            }
            ctx.channel().attr(ChannelAttributes.USER_ID).set(user.id());
        } catch (BizException e) {
            reject(ctx, request, "令牌无效或已过期");
            return;
        }
        ctx.fireChannelRead(msg);
    }

    private void reject(ChannelHandlerContext ctx, FullHttpRequest request, String message) {
        ReferenceCountUtil.release(request);
        byte[] body;
        try {
            body = objectMapper.writeValueAsString(
                    Result.fail(ErrorCode.UNAUTHORIZED.getCode(), message)).getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            log.error("WS 鉴权失败响应序列化失败", e);
            body = new byte[0];
        }
        FullHttpResponse response = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1, HttpResponseStatus.UNAUTHORIZED, Unpooled.wrappedBuffer(body));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json;charset=UTF-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
}
