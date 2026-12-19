package com.simplechat.server.ws.service;

import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.friend.vo.FriendRequestVO;

import java.util.Collection;

/**
 * 投递事件发布：事务提交后写入 Redis Stream，供各网关实例消费。
 */
public interface WsEventPublisher {

    /**
     * 发布新消息事件。
     *
     * @param message 已落库的消息
     */
    void publishMessageNew(MessageVO message);

    /**
     * 发布会话订阅变化事件。
     *
     * @param conversationId 会话 ID
     * @param action         created / removed
     * @param userIds        受影响的用户
     */
    void publishConversationChanged(Long conversationId, String action, Collection<Long> userIds);

    /**
     * 发布定向好友申请事件。
     *
     * @param toUserId 接收方用户 ID
     * @param request  好友申请
     */
    void publishFriendRequest(Long toUserId, FriendRequestVO request);

    /**
     * 发布定向呼叫事件。
     *
     * @param userId 接收方用户 ID
     * @param type   事件类型，取值见 WsProtocol 的 call.* 常量
     * @param data   下发给客户端的数据
     */
    void publishCallEvent(Long userId, String type, Object data);
}
