package com.simplechat.server.media.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 媒体文件。
 */
@Data
@TableName("im_media_file")
public class MediaFile implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 文件 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** MinIO 对象 key（唯一）。 */
    private String fileKey;

    /** 原始文件名。 */
    private String originalName;

    /** MIME 类型。 */
    private String mimeType;

    /** 文件大小（字节）。 */
    private Long sizeBytes;

    /** 语音/视频时长（毫秒），图片为 0。 */
    private Integer durationMs;

    /** 图片宽度，非图片为 0。 */
    private Integer width;

    /** 图片高度，非图片为 0。 */
    private Integer height;

    /** 上传者用户 ID。 */
    private Long uploaderId;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
