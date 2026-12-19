package com.simplechat.server.moment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/**
 * 朋友圈动态媒体。
 */
@Data
@Builder
@Schema(description = "朋友圈动态媒体")
public class MomentMediaVO {

    @Schema(description = "媒体文件 ID（图片或视频）", type = "string", example = "1830000000000000001")
    private Long mediaId;

    @Schema(description = "媒体类型：1-图片，2-视频", example = "1")
    private Integer type;

    @Schema(description = "视频封面图片文件 ID，图片为空", type = "string", example = "1830000000000000004")
    private Long posterFileId;

    @Schema(description = "图片宽度；视频为封面图片宽度", example = "1080")
    private Integer width;

    @Schema(description = "图片高度；视频为封面图片高度", example = "1440")
    private Integer height;

    @Schema(description = "视频时长（毫秒）；图片为 0", example = "12000")
    private Integer durationMs;
}
