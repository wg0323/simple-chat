package com.simplechat.server.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会话。
 */
@Data
@TableName("im_conversation")
public class Conversation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 会话 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 会话唯一键：S:{小ID}:{大ID} 或 G:{群ID}。 */
    private String conversationKey;

    /** 会话类型：1-单聊，2-群聊。 */
    private Integer type;

    /** 群 ID（群聊时非空）。 */
    private Long groupId;

    /** 单聊用户 1（较小 ID）。 */
    private Long user1Id;

    /** 单聊用户 2（较大 ID）。 */
    private Long user2Id;

    /** 会话内最新消息序号。 */
    private Long lastSeq;

    /** 最后一条消息 ID。 */
    private Long lastMessageId;

    /** 最后一条消息时间。 */
    private LocalDateTime lastMessageTime;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
