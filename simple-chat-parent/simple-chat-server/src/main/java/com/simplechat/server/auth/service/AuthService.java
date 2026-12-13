package com.simplechat.server.auth.service;

import com.simplechat.server.auth.dto.RegisterRequest;
import com.simplechat.server.user.vo.UserVO;

/**
 * 认证服务。
 */
public interface AuthService {

    /**
     * 注册账号；注册成功后由客户端重新登录。
     *
     * @param request 注册请求
     */
    void register(RegisterRequest request);

    /**
     * 查询当前用户资料。
     *
     * @param userId 用户 ID
     * @return 用户资料
     */
    UserVO currentUser(Long userId);
}
