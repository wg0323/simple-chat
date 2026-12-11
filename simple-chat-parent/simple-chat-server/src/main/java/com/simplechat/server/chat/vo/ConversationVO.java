package com.simplechat.server.chat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话信息。
 */
@Data
@Schema(description = "会话信息")
public class ConversationVO {

    @Schema(description = "会话 ID", type = "string")
    private Long id;

    @Schema(description = "会话类型：1-单聊，2-群聊")
    private Integer type;

    @Schema(description = "会话标题：好友昵称或群名")
    private String title;

    @Schema(description = "头像文件 ID", type = "string")
    private Long avatarFileId;

    @Schema(description = "最后一条消息")
    private MessageVO lastMessage;

    @Schema(description = "未读消息数")
    private Integer unread;

    @Schema(description = "会话最新序号")
    private Long lastSeq;

    @Schema(description = "我的最后已读序号")
    private Long lastReadSeq;

    @Schema(description = "最后消息时间")
    private LocalDateTime lastMessageTime;
}
