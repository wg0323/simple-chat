package com.simplechat.server.ws.netty;

import com.example.auth.core.error.AuthErrorCode;
import com.example.auth.core.session.AuthStateService;
import com.example.auth.web.security.AccessTokenDecoder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.response.Result;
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
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;

/**
 * 握手鉴权：校验 access token 的签名、端标识、认证版本与会话撤销状态。
 */
@Slf4j
@RequiredArgsConstructor
public class WsAuthHandler extends ChannelInboundHandlerAdapter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AccessTokenDecoder accessTokenDecoder;
    private final AuthStateService authStateService;
    private final String authClientId;
    private final ObjectMapper objectMapper;

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (!(msg instanceof FullHttpRequest request)) {
            ctx.fireChannelRead(msg);
            return;
        }
        String header = request.headers().get(HttpHeaderNames.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.UNAUTHENTICATED, "缺少 Authorization 头");
            return;
        }
        try {
            Jwt jwt = accessTokenDecoder.decode(header.substring(BEARER_PREFIX.length()));
            if (!authClientId.equals(jwt.getClaimAsString("cid"))) {
                reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.CLIENT_MISMATCH, "端不匹配");
                return;
            }
            Long userId;
            try {
                userId = Long.valueOf(jwt.getSubject());
            } catch (NumberFormatException e) {
                reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.TOKEN_INVALID, "令牌主体非法");
                return;
            }
            Number version = jwt.getClaim("ver");
            String familyId = jwt.getClaimAsString("sid");
            if (version == null || familyId == null || familyId.isBlank()) {
                reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.TOKEN_INVALID, "令牌缺少认证状态");
                return;
            }
            AuthStateService.RequestAuthState state =
                    authStateService.loadRequestState(authClientId, userId, familyId);
            if (state.revoked()
                    || state.version() != version.longValue()
                    || !state.state().enabled()) {
                reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.SESSION_REVOKED, "令牌已失效");
                return;
            }
            ctx.channel().attr(ChannelAttributes.USER_ID).set(userId);
        } catch (JwtException e) {
            reject(ctx, request, HttpResponseStatus.UNAUTHORIZED, AuthErrorCode.TOKEN_INVALID, "令牌无效或已过期");
            return;
        } catch (DataAccessException e) {
            log.error("WS 鉴权状态依赖不可用", e);
            reject(ctx, request, HttpResponseStatus.SERVICE_UNAVAILABLE,
                    AuthErrorCode.DEPENDENCY_UNAVAILABLE, "认证服务暂不可用");
            return;
        }
        ctx.pipeline().remove(this);
        ctx.fireChannelRead(msg);
    }

    private void reject(ChannelHandlerContext ctx, FullHttpRequest request, HttpResponseStatus status,
                        AuthErrorCode errorCode, String message) {
        ReferenceCountUtil.release(request);
        byte[] body;
        try {
            body = objectMapper.writeValueAsString(
                            Result.fail(errorCode.getCode(), message))
                    .getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException e) {
            log.error("WS 鉴权失败响应序列化失败", e);
            body = new byte[0];
        }
        FullHttpResponse response = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1, status, Unpooled.wrappedBuffer(body));
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/json;charset=UTF-8");
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }
}
