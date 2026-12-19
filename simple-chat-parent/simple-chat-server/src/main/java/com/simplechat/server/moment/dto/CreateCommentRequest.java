package com.simplechat.server.moment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发表评论请求。
 */
@Data
@Schema(description = "发表评论请求")
public class CreateCommentRequest {

    @Schema(description = "评论内容，1~500 个 Unicode 码点（Emoji 算 1 个字）",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "👍 好看")
    @NotBlank(message = "评论内容不能为空")
    private String content;
}
