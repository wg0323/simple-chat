package com.simplechat.server.friend.vo;

import com.simplechat.server.user.vo.UserVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友申请信息。
 */
@Data
@Schema(description = "好友申请信息")
public class FriendRequestVO {

    @Schema(description = "申请 ID", type = "string")
    private Long id;

    @Schema(description = "申请方")
    private UserVO fromUser;

    @Schema(description = "接收方")
    private UserVO toUser;

    @Schema(description = "申请附言")
    private String applyMessage;

    @Schema(description = "状态：0-待处理，1-已同意，2-已拒绝")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
