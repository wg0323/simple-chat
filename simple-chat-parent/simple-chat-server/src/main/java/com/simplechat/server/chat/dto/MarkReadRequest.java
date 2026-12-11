package com.simplechat.server.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

/**
 * 上报已读位置。
 */
@Data
@Schema(description = "上报已读位置")
public class MarkReadRequest {

    @Schema(description = "已读到的会话序号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "seq 不能为空")
    @PositiveOrZero(message = "seq 不能为负数")
    private Long seq;
}
