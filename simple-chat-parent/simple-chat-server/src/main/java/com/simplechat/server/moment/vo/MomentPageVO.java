package com.simplechat.server.moment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 朋友圈动态分页。
 */
@Data
@Builder
@Schema(description = "朋友圈动态分页")
public class MomentPageVO {

    @Schema(description = "当前页动态，按动态 ID 倒序")
    private List<MomentVO> items;

    @Schema(description = "是否还有更多", example = "true")
    private Boolean hasMore;

    @Schema(description = "下一页游标（上一页最后一条动态 ID），无更多时为空", type = "string",
            example = "1830000000000000010")
    private Long nextCursor;
}
