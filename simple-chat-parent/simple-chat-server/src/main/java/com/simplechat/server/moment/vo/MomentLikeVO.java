package com.simplechat.server.moment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/**
 * 朋友圈点赞结果。
 */
@Data
@Builder
@Schema(description = "朋友圈点赞结果")
public class MomentLikeVO {

    @Schema(description = "动态 ID", type = "string", example = "1830000000000000010")
    private Long momentId;

    @Schema(description = "最新点赞数", example = "4")
    private Integer likeCount;

    @Schema(description = "当前用户是否已点赞", example = "true")
    private Boolean liked;
}
