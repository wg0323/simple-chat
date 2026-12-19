package com.simplechat.server.moment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 朋友圈动态评论。
 */
@Data
@Builder
@Schema(description = "朋友圈动态评论")
public class MomentCommentVO {

    @Schema(description = "评论 ID", type = "string", example = "1830000000000000011")
    private Long id;

    @Schema(description = "动态 ID", type = "string", example = "1830000000000000010")
    private Long momentId;

    @Schema(description = "评论用户 ID", type = "string", example = "1001")
    private Long userId;

    @Schema(description = "评论者昵称", example = "Alice")
    private String authorNickname;

    @Schema(description = "评论者头像文件 ID", type = "string", example = "1830000000000000005")
    private Long authorAvatarFileId;

    @Schema(description = "评论内容", example = "👍 好看")
    private String content;

    @Schema(description = "是否为当前用户发表", example = "true")
    private Boolean mine;

    @Schema(description = "创建时间", example = "2026-12-13 12:00:00")
    private LocalDateTime createTime;
}
