package com.simplechat.server.call.controller;

import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.simplechat.server.call.dto.StartCallRequest;
import com.simplechat.server.call.service.CallService;
import com.simplechat.server.call.service.CallTokenService;
import com.simplechat.server.call.vo.CallTokenVO;
import com.simplechat.server.call.vo.CallVO;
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
 * 一对一视频通话接口。
 */
@Tag(name = "视频通话")
@RestController
@RequestMapping("/api/calls")
@RequiredArgsConstructor
public class CallController {

    private static final String IDEMPOTENCY_KEY_DESC = "幂等键，8~128 位 [A-Za-z0-9_-]";
    private static final String CONTENT_DIGEST_DESC = "请求体摘要，sha-256=:<base64>:";

    private final CallService callService;
    private final CallTokenService callTokenService;

    @Operation(summary = "发起一对一视频通话")
    @ApiResponse(responseCode = "200", description = "通话已发起并通过 WS 通知对方")
    @Idempotent(scope = "call.start")
    @PostMapping
    public Result<CallVO> start(
            @Parameter(description = IDEMPOTENCY_KEY_DESC, required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = CONTENT_DIGEST_DESC, required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @RequestBody @Valid StartCallRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.startCall(authUser.userId(), request));
    }

    @Operation(summary = "接听视频通话")
    @ApiResponse(responseCode = "200", description = "已接通并通知主叫")
    @Idempotent(scope = "call.accept")
    @PostMapping("/{id}/accept")
    public Result<CallVO> accept(
            @Parameter(description = IDEMPOTENCY_KEY_DESC, required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.accept(authUser.userId(), id));
    }

    @Operation(summary = "拒接视频通话")
    @ApiResponse(responseCode = "200", description = "已拒接并通知主叫")
    @Idempotent(scope = "call.reject")
    @PostMapping("/{id}/reject")
    public Result<CallVO> reject(
            @Parameter(description = IDEMPOTENCY_KEY_DESC, required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.reject(authUser.userId(), id));
    }

    @Operation(summary = "主叫取消响铃中的通话")
    @ApiResponse(responseCode = "200", description = "已取消并通知被叫")
    @Idempotent(scope = "call.cancel")
    @PostMapping("/{id}/cancel")
    public Result<CallVO> cancel(
            @Parameter(description = IDEMPOTENCY_KEY_DESC, required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.cancel(authUser.userId(), id));
    }

    @Operation(summary = "挂断通话")
    @ApiResponse(responseCode = "200", description = "已结束并通知对方")
    @Idempotent(scope = "call.end")
    @PostMapping("/{id}/end")
    public Result<CallVO> end(
            @Parameter(description = IDEMPOTENCY_KEY_DESC, required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.end(authUser.userId(), id));
    }

    @Operation(summary = "查询通话信息")
    @ApiResponse(responseCode = "200", description = "通话信息，仅主叫/被叫可查")
    @GetMapping("/{id}")
    public Result<CallVO> get(
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callService.getCall(authUser.userId(), id));
    }

    @Operation(summary = "获取 LiveKit 房间访问令牌")
    @ApiResponse(responseCode = "200", description = "LiveKit 信令地址、房间名与短期 JWT")
    @GetMapping("/{id}/token")
    public Result<CallTokenVO> token(
            @Parameter(description = "通话 ID", required = true) @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(callTokenService.createToken(authUser.userId(), id));
    }
}
