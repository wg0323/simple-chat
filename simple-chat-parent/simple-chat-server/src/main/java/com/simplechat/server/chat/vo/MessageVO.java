package com.simplechat.server.chat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息信息。
 */
@Data
@Schema(description = "消息信息")
public class MessageVO {

    @Schema(description = "消息 ID", type = "string")
    private Long id;

    @Schema(description = "会话 ID", type = "string")
    private Long conversationId;

    @Schema(description = "会话内序号")
    private Long seq;

    @Schema(description = "发送者用户 ID", type = "string")
    private Long senderId;

    @Schema(description = "消息类型：1-文本，2-图片，3-语音，4-系统")
    private Integer type;

    @Schema(description = "消息内容 JSON")
    private String content;

    @Schema(description = "客户端消息 ID")
    private String clientMsgId;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
