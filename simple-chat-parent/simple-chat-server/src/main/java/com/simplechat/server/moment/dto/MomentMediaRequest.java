package com.simplechat.server.moment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 朋友圈动态媒体项。
 */
@Data
@Schema(description = "朋友圈动态媒体项")
public class MomentMediaRequest {

    @Schema(description = "媒体文件 ID（须为当前用户上传）", type = "string",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "1830000000000000001")
    @NotNull(message = "媒体文件 ID 不能为空")
    private Long fileId;

    @Schema(description = "媒体类型：image-图片，video-视频", allowableValues = {"image", "video"},
            requiredMode = Schema.RequiredMode.REQUIRED, example = "image")
    @NotBlank(message = "媒体类型不能为空")
    private String type;

    @Schema(description = "视频封面图片文件 ID（视频必填，须为当前用户上传的 JPEG/PNG；图片为空）",
            type = "string", example = "1830000000000000004")
    private Long posterFileId;
}
