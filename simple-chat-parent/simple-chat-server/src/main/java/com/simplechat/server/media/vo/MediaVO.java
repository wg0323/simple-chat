package com.simplechat.server.media.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/**
 * 媒体上传结果。
 */
@Data
@Builder
@Schema(description = "媒体文件信息")
public class MediaVO {

    @Schema(description = "文件 ID", type = "string", example = "1840000000000000003")
    private Long id;

    @Schema(description = "原始文件名", example = "photo.png")
    private String fileName;

    @Schema(description = "MIME 类型", example = "image/png")
    private String mimeType;

    @Schema(description = "文件大小（字节）", example = "204800")
    private Integer sizeBytes;

    @Schema(description = "访问地址", example = "/api/media/1840000000000000003")
    private String url;

    @Schema(description = "语音时长（毫秒）", example = "0")
    private Integer durationMs;

    @Schema(description = "图片宽度", example = "1080")
    private Integer width;

    @Schema(description = "图片高度", example = "1440")
    private Integer height;
}
