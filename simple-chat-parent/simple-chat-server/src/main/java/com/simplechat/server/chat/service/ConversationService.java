package com.simplechat.server.chat.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.entity.ConversationMember;
import com.simplechat.server.chat.vo.ConversationVO;

import java.util.List;

/**
 * 会话服务。
 */
public interface ConversationService extends IService<Conversation> {

    Conversation getOrCreateSingle(Long userId, Long peerUserId);

    Conversation createGroupConversation(Long groupId, List<Long> userIds);

    Conversation requireMember(Long userId, Long conversationId);

    ConversationMember getMember(Long conversationId, Long userId);

    ConversationVO getSingleVO(Long userId, Long peerUserId);

    List<ConversationVO> listConversations(Long userId);

    void markRead(Long userId, Long conversationId, Long seq);
}
