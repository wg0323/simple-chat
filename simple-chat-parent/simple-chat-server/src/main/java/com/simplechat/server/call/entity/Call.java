package com.simplechat.server.call.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 一对一视频通话记录。
 */
@Data
@TableName("im_call")
public class Call implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通话 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** LiveKit 房间名：call_{id}。 */
    private String roomName;

    /** 单聊会话 ID。 */
    private Long conversationId;

    /** 主叫用户 ID。 */
    private Long callerId;

    /** 被叫用户 ID。 */
    private Long calleeId;

    /** 通话状态：1-响铃中，2-通话中，3-已结束，4-已拒接，5-已取消，6-超时未接。 */
    private Integer status;

    /** 接通时间。 */
    private LocalDateTime acceptTime;

    /** 结束时间。 */
    private LocalDateTime endTime;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
