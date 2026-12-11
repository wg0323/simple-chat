package com.simplechat.server.friend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送好友申请请求。
 */
@Data
@Schema(description = "发送好友申请请求")
public class SendFriendRequestRequest {

    @Schema(description = "目标用户 ID", type = "string", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "目标用户不能为空")
    private Long toUserId;

    @Schema(description = "申请附言，最多 128 个字符", example = "我是 Alice")
    @Size(max = 128, message = "申请附言不能超过 128 个字符")
    private String message;
}
