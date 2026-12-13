package com.simplechat.server.friend.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.server.friend.dto.SendFriendRequestRequest;
import com.simplechat.server.friend.service.FriendService;
import com.simplechat.server.friend.vo.FriendRequestVO;
import com.simplechat.server.friend.vo.FriendVO;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 好友接口。
 */
@Tag(name = "好友")
@RestController
@RequestMapping("/api/friends")
@RequiredArgsConstructor
public class FriendController {

    private final FriendService friendService;

    @Operation(summary = "好友列表")
    @ApiResponse(responseCode = "200", description = "好友列表")
    @GetMapping
    public Result<List<FriendVO>> list(@AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(friendService.listFriends(authUser.userId()));
    }

    @Operation(summary = "好友申请列表")
    @ApiResponse(responseCode = "200", description = "收到或发出的申请")
    @GetMapping("/requests")
    public Result<List<FriendRequestVO>> requests(
            @Parameter(description = "incoming-收到，outgoing-发出")
            @RequestParam(defaultValue = "incoming") String type,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(friendService.listRequests(authUser.userId(), type));
    }

    @Operation(summary = "发送好友申请")
    @ApiResponse(responseCode = "200", description = "申请已发送；同 key 重放返回首次结果")
    @Idempotent(scope = "friend.request.send")
    @PostMapping("/requests")
    public Result<Void> sendRequest(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @RequestBody @Valid SendFriendRequestRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        friendService.sendRequest(authUser.userId(), request);
        return Result.ok();
    }

    @Operation(summary = "同意好友申请")
    @ApiResponse(responseCode = "200", description = "已同意；同 key 重放返回首次结果")
    @Idempotent(scope = "friend.request.accept")
    @PostMapping("/requests/{id}/accept")
    public Result<Void> accept(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "申请 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        friendService.accept(authUser.userId(), id);
        return Result.ok();
    }

    @Operation(summary = "拒绝好友申请")
    @ApiResponse(responseCode = "200", description = "已拒绝；同 key 重放返回首次结果")
    @Idempotent(scope = "friend.request.reject")
    @PostMapping("/requests/{id}/reject")
    public Result<Void> reject(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "申请 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        friendService.reject(authUser.userId(), id);
        return Result.ok();
    }
}
