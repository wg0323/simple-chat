package com.simplechat.server.group.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 群信息。
 */
@Data
@Schema(description = "群信息")
public class GroupVO {

    @Schema(description = "群 ID", type = "string")
    private Long id;

    @Schema(description = "群名称")
    private String name;

    @Schema(description = "群头像文件 ID", type = "string")
    private Long avatarFileId;

    @Schema(description = "群主用户 ID", type = "string")
    private Long ownerId;

    @Schema(description = "成员数量")
    private Integer memberCount;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "成员列表")
    private List<GroupMemberVO> members;
}
