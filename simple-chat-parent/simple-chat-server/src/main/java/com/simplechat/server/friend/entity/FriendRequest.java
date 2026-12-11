package com.simplechat.server.friend.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 好友申请。
 */
@Data
@TableName("im_friend_request")
public class FriendRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 申请 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 申请方用户 ID。 */
    private Long fromUserId;

    /** 接收方用户 ID。 */
    private Long toUserId;

    /** 申请附言。 */
    private String applyMessage;

    /** 状态：0-待处理，1-已同意，2-已拒绝。 */
    private Integer status;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
