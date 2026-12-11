package com.simplechat.server.group.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建群聊请求。
 */
@Data
@Schema(description = "创建群聊请求")
public class CreateGroupRequest {

    @Schema(description = "群名称，最多 64 个字符", example = "产品讨论组")
    @NotBlank(message = "群名称不能为空")
    @Size(max = 64, message = "群名称不能超过 64 个字符")
    private String name;

    @Schema(description = "成员用户 ID 列表，不含创建者", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "至少选择一位成员")
    private List<Long> memberIds;
}
