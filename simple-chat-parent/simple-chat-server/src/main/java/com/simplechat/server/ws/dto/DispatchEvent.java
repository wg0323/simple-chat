package com.simplechat.server.ws.dto;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

import java.util.List;

/**
 * 写入 Redis Stream 的投递事件。
 */
@Data
public class DispatchEvent {

    /**
     * 事件类型：message.new / conversation.changed / friend.request / call.*。
     */
    private String type;

    /**
     * 会话 ID，消息与订阅变化事件必填。
     */
    private Long conversationId;

    /**
     * 订阅变化动作：created / removed。
     */
    private String action;

    /**
     * 订阅变化影响的用户，仅用于更新各网关的本地订阅表。
     */
    private List<Long> userIds;

    /**
     * 定向事件的目标用户，仅 friend.request 使用。
     */
    private Long userId;

    /**
     * 下发给客户端的 data 节点。
     */
    private JsonNode data;
}
