package com.simplechat.server.group.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 群。
 */
@Data
@TableName("im_chat_group")
public class ChatGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 群 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 群名称。 */
    private String name;

    /** 群头像文件 ID。 */
    private Long avatarFileId;

    /** 群主用户 ID。 */
    private Long ownerId;

    /** 成员数量（冗余）。 */
    private Integer memberCount;

    /** 逻辑删除：0-未删除，1-已删除。 */
    private Integer isDeleted;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
