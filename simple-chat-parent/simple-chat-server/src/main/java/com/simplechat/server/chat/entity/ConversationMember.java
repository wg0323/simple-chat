package com.simplechat.server.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会话成员与已读位点。
 */
@Data
@TableName("im_conversation_member")
public class ConversationMember implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 记录 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 会话 ID。 */
    private Long conversationId;

    /** 用户 ID。 */
    private Long userId;

    /** 最后已读消息序号。 */
    private Long lastReadSeq;

    /** 加入会话时的会话序号。 */
    private Long joinSeq;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
