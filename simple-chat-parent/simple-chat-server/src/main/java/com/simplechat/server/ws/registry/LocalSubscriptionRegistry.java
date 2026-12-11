package com.simplechat.server.ws.registry;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 本机会话订阅表：convId → 本机 userIds 与 userId → convIds。
 */
@Component
public class LocalSubscriptionRegistry {

    private final ConcurrentMap<Long, Set<Long>> conversationUsers = new ConcurrentHashMap<>();
    private final ConcurrentMap<Long, Set<Long>> userConversations = new ConcurrentHashMap<>();

    /**
     * 连接建立时按用户加载其全部会话订阅。
     *
     * @param userId          用户 ID
     * @param conversationIds 会话 ID 集合
     */
    public void addUser(Long userId, Collection<Long> conversationIds) {
        Set<Long> conversations = userConversations.computeIfAbsent(
                userId, key -> ConcurrentHashMap.newKeySet());
        conversations.addAll(conversationIds);
        conversationIds.forEach(conversationId ->
                conversationUsers.computeIfAbsent(conversationId, key -> ConcurrentHashMap.newKeySet()).add(userId));
    }

    /**
     * 用户在本机全部连接断开时移除其订阅。
     *
     * @param userId 用户 ID
     */
    public void removeUser(Long userId) {
        Set<Long> conversations = userConversations.remove(userId);
        if (conversations == null) {
            return;
        }
        conversations.forEach(this::detach);
    }

    /**
     * 会话新增成员，仅当该用户在本机有连接时建立映射。
     *
     * @param conversationId 会话 ID
     * @param userId         用户 ID
     */
    public void addMember(Long conversationId, Long userId) {
        Set<Long> conversations = userConversations.get(userId);
        if (conversations == null) {
            return;
        }
        conversations.add(conversationId);
        conversationUsers.computeIfAbsent(conversationId, key -> ConcurrentHashMap.newKeySet()).add(userId);
    }

    /**
     * 会话移除成员。
     *
     * @param conversationId 会话 ID
     * @param userId         用户 ID
     */
    public void removeMember(Long conversationId, Long userId) {
        Set<Long> conversations = userConversations.get(userId);
        if (conversations != null) {
            conversations.remove(conversationId);
        }
        Set<Long> users = conversationUsers.get(conversationId);
        if (users == null) {
            return;
        }
        users.remove(userId);
        if (users.isEmpty()) {
            conversationUsers.remove(conversationId, users);
        }
    }

    /**
     * 查询会话在本机的订阅用户。
     *
     * @param conversationId 会话 ID
     * @return 本机订阅用户 ID 集合，无订阅时为空集
     */
    public Set<Long> usersOf(Long conversationId) {
        Set<Long> users = conversationUsers.get(conversationId);
        return users == null ? Set.of() : Set.copyOf(users);
    }

    private void detach(Long conversationId) {
        Set<Long> users = conversationUsers.get(conversationId);
        if (users == null) {
            return;
        }
        users.removeIf(userId -> !userConversations.containsKey(userId));
        if (users.isEmpty()) {
            conversationUsers.remove(conversationId, users);
        }
    }
}
