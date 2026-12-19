package com.simplechat.server.friend.controller;

import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.simplechat.server.friend.service.FriendQrService;
import com.simplechat.server.friend.vo.FriendQrCodeVO;
import com.simplechat.server.friend.vo.FriendQrProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 好友二维码接口。
 */
@Tag(name = "好友二维码")
@RestController
@RequestMapping("/api/friends")
@RequiredArgsConstructor
public class FriendQrController {

    private final FriendQrService friendQrService;

    @Operation(summary = "生成我的好友二维码")
    @ApiResponse(responseCode = "200", description = "二维码内容与过期时间")
    @GetMapping("/qr-code")
    public Result<FriendQrCodeVO> generate(@AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(friendQrService.generateCode(authUser.userId()));
    }

    @Operation(summary = "解析好友二维码")
    @ApiResponse(responseCode = "200", description = "二维码对应的用户资料与关系状态")
    @GetMapping("/qr")
    public Result<FriendQrProfileVO> resolve(
            @Parameter(description = "二维码令牌", required = true)
            @RequestParam String token,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(friendQrService.resolve(authUser.userId(), token));
    }

    @Operation(summary = "重置我的好友二维码")
    @ApiResponse(responseCode = "200", description = "已重置，旧二维码立即失效")
    @Idempotent(scope = "friend.qr.reset")
    @PostMapping("/qr-code/reset")
    public Result<Void> reset(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        friendQrService.resetCode(authUser.userId());
        return Result.ok();
    }
}
