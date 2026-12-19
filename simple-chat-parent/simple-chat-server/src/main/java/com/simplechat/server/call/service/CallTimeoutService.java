package com.simplechat.server.call.service;

/**
 * 通话超时与滞留清理服务。
 */
public interface CallTimeoutService {

    /**
     * 扫描响铃超时与超长通话并收敛为终态。
     */
    void sweep();
}
