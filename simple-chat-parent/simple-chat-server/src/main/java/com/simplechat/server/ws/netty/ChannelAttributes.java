package com.simplechat.server.ws.netty;

import io.netty.util.AttributeKey;

/**
 * 连接属性键。
 */
public final class ChannelAttributes {

    /**
     * 握手鉴权通过后写入的用户 ID。
     */
    public static final AttributeKey<Long> USER_ID = AttributeKey.valueOf("ws.userId");

    private ChannelAttributes() {
    }
}
