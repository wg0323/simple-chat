package com.simplechat.server.moment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 朋友圈动态。
 */
@Data
@TableName("im_moment")
public class Moment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 动态 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 作者用户 ID。 */
    private Long userId;

    /** 文字内容（≤1500 个 Unicode 码点）。 */
    private String content;

    /** 媒体类型：0-无媒体，1-图片，2-视频。 */
    private Integer mediaType;

    /** 媒体数量：图片 1~9 张或视频 1 个，无媒体为 0。 */
    private Integer mediaCount;

    /** 点赞数（冗余计数）。 */
    private Integer likeCount;

    /** 评论数（冗余计数，仅未删除评论）。 */
    private Integer commentCount;

    /** 逻辑删除：0-未删除，1-已删除。 */
    private Integer isDeleted;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
