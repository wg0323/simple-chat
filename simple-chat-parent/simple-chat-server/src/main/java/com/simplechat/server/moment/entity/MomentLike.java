package com.simplechat.server.moment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 朋友圈动态点赞。
 */
@Data
@TableName("im_moment_like")
public class MomentLike implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 点赞记录 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 动态 ID。 */
    private Long momentId;

    /** 点赞用户 ID。 */
    private Long userId;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
