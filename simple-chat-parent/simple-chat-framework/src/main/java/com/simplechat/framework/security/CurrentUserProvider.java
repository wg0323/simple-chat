package com.simplechat.framework.security;

/**
 * 当前登录用户提供者，供幂等等跨领域组件读取稳定用户 ID。
 */
public interface CurrentUserProvider {

    /**
     * @return 当前登录用户 ID，未登录返回 null
     */
    String getUserId();
}
