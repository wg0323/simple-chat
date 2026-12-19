package com.simplechat.server.moment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 朋友圈动态媒体。
 */
@Data
@TableName("im_moment_media")
public class MomentMedia implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 记录 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 动态 ID。 */
    private Long momentId;

    /** 媒体文件 ID（im_media_file.id，图片或视频）。 */
    private Long mediaId;

    /** 媒体类型：1-图片，2-视频。 */
    private Integer mediaType;

    /** 视频封面图片文件 ID，图片为空。 */
    private Long posterFileId;

    /** 展示顺序：0~8。 */
    private Integer sortOrder;

    /** 图片宽度；视频为封面图片宽度。 */
    private Integer width;

    /** 图片高度；视频为封面图片高度。 */
    private Integer height;

    /** 视频时长（毫秒）；图片为 0。 */
    private Integer durationMs;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
