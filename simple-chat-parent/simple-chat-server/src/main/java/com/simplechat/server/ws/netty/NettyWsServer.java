package com.simplechat.server.ws.netty;

import com.example.auth.core.config.AuthProperties;
import com.example.auth.core.session.AuthStateService;
import com.example.auth.web.security.AccessTokenDecoder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.server.ws.config.WsProperties;
import com.simplechat.server.ws.presence.PresenceStore;
import com.simplechat.server.ws.service.WsSessionService;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.DefaultThreadFactory;
import io.netty.util.concurrent.EventExecutorGroup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

/**
 * Netty WebSocket 网关：JSON 文本帧，握手 Header 鉴权，读空闲超时断开。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NettyWsServer implements SmartLifecycle {

    private static final int MAX_FRAME_SIZE = 65536;
    private static final int MAX_HTTP_CONTENT_LENGTH = 65536;
    /** 与 app.auth.clients 下的端标识保持一致。 */
    private static final String AUTH_CLIENT_ID = "app";

    private final WsProperties properties;
    private final WsSessionService sessionService;
    private final PresenceStore presenceStore;
    private final ObjectMapper objectMapper;
    private final AccessTokenDecoder accessTokenDecoder;
    private final AuthStateService authStateService;
    private final AuthProperties authProperties;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private EventExecutorGroup authExecutorGroup;
    private Channel serverChannel;

    @Override
    public void start() {
        if (!authProperties.getClients().containsKey(AUTH_CLIENT_ID)) {
            throw new IllegalStateException(
                    "WS 认证端标识 " + AUTH_CLIENT_ID + " 未在 app.auth.clients 中配置");
        }
        bossGroup = new NioEventLoopGroup(1, new DefaultThreadFactory("ws-boss"));
        workerGroup = new NioEventLoopGroup(0, new DefaultThreadFactory("ws-worker"));
        authExecutorGroup = new DefaultEventExecutorGroup(2, new DefaultThreadFactory("ws-auth"));
        ServerBootstrap bootstrap = new ServerBootstrap()
                .group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .option(ChannelOption.SO_BACKLOG, 1024)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel channel) {
                        ChannelPipeline pipeline = channel.pipeline();
                        pipeline.addLast(new HttpServerCodec());
                        pipeline.addLast(new HttpObjectAggregator(MAX_HTTP_CONTENT_LENGTH));
                        pipeline.addLast(authExecutorGroup, new WsAuthHandler(
                                accessTokenDecoder, authStateService, AUTH_CLIENT_ID, objectMapper));
                        pipeline.addLast(new WebSocketServerProtocolHandler(
                                properties.getPath(), null, true, MAX_FRAME_SIZE));
                        pipeline.addLast(new IdleStateHandler(
                                properties.getIdleTimeoutSeconds(), 0, 0, TimeUnit.SECONDS));
                        pipeline.addLast(new WsFrameHandler(
                                properties, sessionService, presenceStore, objectMapper));
                    }
                });
        try {
            serverChannel = bootstrap.bind(properties.getPort()).sync().channel();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            shutdownEventLoops();
            throw new IllegalStateException("WS 网关启动被中断", e);
        } catch (RuntimeException e) {
            shutdownEventLoops();
            throw e;
        }
        log.info("WS 网关已启动: port={}, path={}, instance={}",
                port(), properties.getPath(), properties.getInstanceId());
    }

    @Override
    public void stop() {
        if (serverChannel != null) {
            serverChannel.close().syncUninterruptibly();
        }
        shutdownEventLoops();
        log.info("WS 网关已停止: instance={}", properties.getInstanceId());
    }

    @Override
    public boolean isRunning() {
        return serverChannel != null && serverChannel.isActive();
    }

    /**
     * 实际监听端口，配置为 0 时返回随机端口。
     *
     * @return 监听端口
     */
    public int port() {
        if (serverChannel == null || !(serverChannel.localAddress() instanceof InetSocketAddress address)) {
            return properties.getPort();
        }
        return address.getPort();
    }

    private void shutdownEventLoops() {
        if (workerGroup != null) {
            workerGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
        }
        if (authExecutorGroup != null) {
            authExecutorGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
        }
    }
}
