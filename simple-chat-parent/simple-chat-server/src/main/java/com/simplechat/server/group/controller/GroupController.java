package com.simplechat.server.group.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.server.group.dto.CreateGroupRequest;
import com.simplechat.server.group.service.GroupService;
import com.simplechat.server.group.vo.GroupVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 群接口。
 */
@Tag(name = "群")
@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    @Operation(summary = "创建群聊")
    @ApiResponse(responseCode = "200", description = "创建成功，返回群信息；同 key 重放返回首次结果")
    @Idempotent(scope = "group.create")
    @PostMapping
    public Result<GroupVO> create(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @RequestBody @Valid CreateGroupRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(groupService.create(authUser.userId(), request));
    }

    @Operation(summary = "群详情")
    @ApiResponse(responseCode = "200", description = "群信息与成员列表")
    @GetMapping("/{id}")
    public Result<GroupVO> detail(
            @Parameter(description = "群 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(groupService.detail(authUser.userId(), id));
    }
}
