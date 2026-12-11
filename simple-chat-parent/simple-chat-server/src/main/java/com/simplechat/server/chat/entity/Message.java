package com.simplechat.server.chat.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消息。
 */
@Data
@TableName("im_message")
public class Message implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 会话 ID。 */
    private Long conversationId;

    /** 会话内单调递增序号。 */
    private Long seq;

    /** 发送者用户 ID；系统消息为 0。 */
    private Long senderId;

    /** 消息类型：1-文本，2-图片，3-语音，4-系统。 */
    private Integer type;

    /** 消息内容 JSON。 */
    private String content;

    /** 客户端消息 ID（幂等），系统消息为 NULL。 */
    private String clientMsgId;

    /** 状态：0-正常。 */
    private Integer status;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
