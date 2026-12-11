package com.simplechat.server.ws.protocol;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 服务端下发帧：{type, data}。
 */
@Data
@AllArgsConstructor
public class WsPacket {

    /**
     * 帧类型。
     */
    private String type;

    /**
     * 帧数据。
     */
    private Object data;
}
