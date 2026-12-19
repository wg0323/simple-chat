package com.simplechat.server.call.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 发起视频通话请求。
 */
@Data
@Schema(description = "发起视频通话请求")
public class StartCallRequest {

    /**
     * 单聊会话 ID。
     */
    @NotNull(message = "会话 ID 不能为空")
    @Schema(description = "单聊会话 ID", type = "string", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long conversationId;
}
