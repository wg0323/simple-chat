package com.simplechat.server.call.service;

/**
 * 用户通话占位锁：同一用户同时只能处于一路响铃或通话。
 */
public interface CallLockService {

    /**
     * 尝试占用用户通话位。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     * @return 是否占用成功
     */
    boolean tryLock(Long userId, Long callId);

    /**
     * 接通后延长占位锁 TTL，仅当锁仍属于该通话时生效。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     */
    void markActive(Long userId, Long callId);

    /**
     * 释放用户通话位，仅当锁仍属于该通话时删除。
     *
     * @param userId 用户 ID
     * @param callId 通话 ID
     */
    void unlock(Long userId, Long callId);
}
