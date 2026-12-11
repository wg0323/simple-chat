package com.simplechat.server.ws.presence;

/**
 * 在线状态存储：im:online:{userId} 保存 nodeId:connId 集合，支持同用户多端。
 */
public interface PresenceStore {

    /**
     * 注册在线连接并刷新过期时间。
     *
     * @param userId         用户 ID
     * @param instanceMember 实例与连接标识 nodeId:connId
     */
    void online(Long userId, String instanceMember);

    /**
     * 心跳续期，仅当该连接仍在集合中时刷新。
     *
     * @param userId         用户 ID
     * @param instanceMember 实例与连接标识
     */
    void refresh(Long userId, String instanceMember);

    /**
     * 断开时移除连接，集合为空则删除 key。
     *
     * @param userId         用户 ID
     * @param instanceMember 实例与连接标识
     */
    void offline(Long userId, String instanceMember);
}
