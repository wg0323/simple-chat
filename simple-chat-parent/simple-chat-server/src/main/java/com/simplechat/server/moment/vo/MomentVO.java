package com.simplechat.server.moment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 朋友圈动态。
 */
@Data
@Builder
@Schema(description = "朋友圈动态")
public class MomentVO {

    @Schema(description = "动态 ID", type = "string", example = "1830000000000000010")
    private Long id;

    @Schema(description = "作者用户 ID", type = "string", example = "1001")
    private Long userId;

    @Schema(description = "作者昵称", example = "Alice")
    private String authorNickname;

    @Schema(description = "作者头像文件 ID", type = "string", example = "1830000000000000005")
    private Long authorAvatarFileId;

    @Schema(description = "文字内容", example = "周末")
    private String content;

    @Schema(description = "媒体类型：0-无媒体，1-图片，2-视频", example = "1")
    private Integer mediaType;

    @Schema(description = "媒体数量", example = "2")
    private Integer mediaCount;

    @Schema(description = "媒体列表（按展示顺序）")
    private List<MomentMediaVO> media;

    @Schema(description = "点赞数", example = "3")
    private Integer likeCount;

    @Schema(description = "评论数（仅未删除评论）", example = "1")
    private Integer commentCount;

    @Schema(description = "当前用户是否已点赞", example = "false")
    private Boolean liked;

    @Schema(description = "是否为当前用户发布", example = "true")
    private Boolean mine;

    @Schema(description = "评论预览（最新 3 条，时间正序）")
    private List<MomentCommentVO> comments;

    @Schema(description = "创建时间", example = "2026-12-13 12:00:00")
    private LocalDateTime createTime;
}
