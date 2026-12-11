package com.simplechat.server.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送消息请求。
 */
@Data
@Schema(description = "发送消息请求")
public class SendMessageRequest {

    @Schema(description = "会话 ID", type = "string", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "会话 ID 不能为空")
    private Long conversationId;

    @Schema(description = "消息类型：1-文本，2-图片，3-语音", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "消息类型不能为空")
    private Integer type;

    @Schema(description = "消息内容 JSON，例如 {\"text\":\"hello\"}",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "消息内容不能为空")
    private String content;

    @Schema(description = "客户端消息 ID，用于重发幂等", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "clientMsgId 不能为空")
    @Size(max = 64, message = "clientMsgId 不能超过 64 个字符")
    private String clientMsgId;
}
