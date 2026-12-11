package com.simplechat.server.auth.controller;

import com.simplechat.common.response.Result;
import com.simplechat.framework.security.AuthUser;
import com.simplechat.server.auth.dto.LoginRequest;
import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.auth.service.AuthService;
import com.simplechat.server.auth.vo.TokenVO;
import com.simplechat.server.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册")
    @ApiResponse(responseCode = "200", description = "注册成功，返回令牌")
    @PostMapping("/register")
    public Result<TokenVO> register(@RequestBody @Valid RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录")
    @ApiResponse(responseCode = "200", description = "登录成功，返回令牌")
    @PostMapping("/login")
    public Result<TokenVO> login(@RequestBody @Valid LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "登出")
    @ApiResponse(responseCode = "200", description = "登出成功")
    @PostMapping("/logout")
    public Result<Void> logout(
            @Parameter(description = "Bearer 令牌", required = true)
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(authorization);
        return Result.ok();
    }

    @Operation(summary = "当前用户")
    @ApiResponse(responseCode = "200", description = "当前登录用户信息")
    @GetMapping("/me")
    public Result<UserVO> me(@AuthenticationPrincipal AuthUser authUser) {
        return Result.ok(authService.currentUser(authUser.id()));
    }
}
