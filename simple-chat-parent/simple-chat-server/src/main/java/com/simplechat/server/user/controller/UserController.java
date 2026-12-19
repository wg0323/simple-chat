package com.simplechat.server.user.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.idempotency.Idempotent;
import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.server.user.dto.UpdateProfileRequest;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.user.vo.UserProfileVO;
import com.simplechat.server.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户资料接口。
 */
@Tag(name = "用户")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "搜索用户")
    @ApiResponse(responseCode = "200", description = "用户名前缀或手机号精确匹配的用户列表")
    @GetMapping("/search")
    public Result<List<UserVO>> search(
            @Parameter(description = "用户名前缀或手机号", required = true)
            @RequestParam String keyword,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(userService.search(authUser.userId(), keyword));
    }

    @Operation(summary = "查看用户资料")
    @ApiResponse(responseCode = "200", description = "用户资料及与当前用户的关系状态")
    @GetMapping("/{id}")
    public Result<UserProfileVO> getProfile(
            @Parameter(description = "用户 ID", required = true)
            @PathVariable Long id,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(userService.getProfile(authUser.userId(), id));
    }

    @Operation(summary = "修改我的资料")
    @ApiResponse(responseCode = "200", description = "修改后的用户资料；同 key 重放返回首次结果")
    @Idempotent(scope = "user.profile.update")
    @PutMapping("/me")
    public Result<UserVO> updateProfile(
            @Parameter(description = "幂等键，8~128 位 [A-Za-z0-9_-]", required = true)
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Parameter(description = "请求体摘要，sha-256=:<base64>:", required = true)
            @RequestHeader(value = "Content-Digest", required = false) String contentDigest,
            @RequestBody @Valid UpdateProfileRequest request,
            @AuthenticationPrincipal AuthPrincipal authUser) {
        return Result.ok(userService.updateProfile(authUser.userId(), request));
    }
}
