package com.simplechat.server.call.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通话信息。
 */
@Data
@Schema(description = "通话信息")
public class CallVO {

    @Schema(description = "通话 ID", type = "string")
    private Long id;

    @Schema(description = "单聊会话 ID", type = "string")
    private Long conversationId;

    @Schema(description = "主叫用户 ID", type = "string")
    private Long callerId;

    @Schema(description = "被叫用户 ID", type = "string")
    private Long calleeId;

    @Schema(description = "通话状态：1-响铃中，2-通话中，3-已结束，4-已拒接，5-已取消，6-超时未接")
    private Integer status;

    @Schema(description = "接通时间")
    private LocalDateTime acceptTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
