package com.simplechat.framework.security;

/**
 * 令牌黑名单。
 */
public interface TokenBlacklistService {

    void blacklist(AuthUser user);

    boolean isBlacklisted(String jti);
}
