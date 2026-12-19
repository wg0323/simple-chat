package com.simplechat.server.moment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 发布朋友圈动态请求。
 */
@Data
@Schema(description = "发布朋友圈动态请求")
public class CreateMomentRequest {

    @Schema(description = "文字内容，0~1500 个 Unicode 码点（Emoji 算 1 个字）；无媒体时必填", example = "周末")
    private String content;

    @Schema(description = "媒体列表：1~9 张图片，或 1 个视频；图片与视频不能混排；可为空")
    @Valid
    private List<@NotNull(message = "媒体项不能为空") MomentMediaRequest> media;
}
