package com.simplechat.server.ws.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 从 Redis Stream 读出的一条事件记录。
 */
@Data
@AllArgsConstructor
public class StreamEvent {

    /**
     * Stream 记录 ID。
     */
    private String id;

    /**
     * 事件 JSON。
     */
    private String payload;
}
