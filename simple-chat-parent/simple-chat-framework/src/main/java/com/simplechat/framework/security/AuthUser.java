package com.simplechat.framework.security;

import java.util.Date;

/**
 * 已认证用户信息。
 *
 * @param id         用户 ID
 * @param username   用户名
 * @param jti        令牌唯一标识
 * @param expiration 过期时间
 */
public record AuthUser(Long id, String username, String jti, Date expiration) {
}
