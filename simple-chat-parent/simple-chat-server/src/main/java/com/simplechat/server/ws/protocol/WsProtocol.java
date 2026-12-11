package com.simplechat.server.ws.protocol;

/**
 * WebSocket 协议与投递事件的常量。
 */
public final class WsProtocol {

    /**
     * Stream 事件字段名。
     */
    public static final String STREAM_FIELD = "event";

    public static final String TYPE_READY = "ready";
    public static final String TYPE_PING = "ping";
    public static final String TYPE_PONG = "pong";
    public static final String TYPE_ERROR = "error";
    public static final String TYPE_MESSAGE_NEW = "message.new";
    public static final String TYPE_CONVERSATION_CHANGED = "conversation.changed";
    public static final String TYPE_FRIEND_REQUEST = "friend.request";

    public static final String ACTION_CREATED = "created";
    public static final String ACTION_REMOVED = "removed";

    private WsProtocol() {
    }
}
