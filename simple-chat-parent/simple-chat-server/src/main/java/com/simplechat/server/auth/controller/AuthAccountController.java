package com.simplechat.server.auth.controller;

import com.example.auth.core.model.AuthPrincipal;
import com.simplechat.common.response.Result;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.AuthService;
import com.simplechat.server.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号接口；登录、刷新、登出与会话接口由 auth-starter 按配置注册。
 */
@Tag(name = "认证", description = "注册与当前用户资料")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthAccountController {

    private final AuthService authService;

    @Operation(summary = "注册", description = "创建账号；注册成功后需要重新登录")
    @ApiResponse(responseCode = "200", description = "注册成功")
    @PostMapping("/register")
    public Result<Void> register(@RequestBody @Valid RegisterRequest request) {
        authService.register(request);
        return Result.ok();
    }

    @Operation(summary = "当前用户", description = "返回当前登录用户的完整资料")
    @ApiResponse(responseCode = "200", description = "当前登录用户信息")
    @GetMapping("/me")
    public Result<UserVO> me(@AuthenticationPrincipal AuthPrincipal principal) {
        return Result.ok(authService.currentUser(principal.userId()));
    }
}
