package com.simplechat.server.moment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 朋友圈动态评论。
 */
@Data
@TableName("im_moment_comment")
public class MomentComment implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 评论 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 动态 ID。 */
    private Long momentId;

    /** 评论用户 ID。 */
    private Long userId;

    /** 评论内容（≤500 个 Unicode 码点）。 */
    private String content;

    /** 逻辑删除：0-未删除，1-已删除。 */
    private Integer isDeleted;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
