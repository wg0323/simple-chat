package com.simplechat.server.chat.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.simplechat.server.chat.dto.SendMessageRequest;
import com.simplechat.server.chat.entity.Message;
import com.simplechat.server.chat.vo.MessageVO;

import java.util.List;

/**
 * 消息服务。
 */
public interface MessageService extends IService<Message> {

    MessageVO send(Long senderId, SendMessageRequest request);

    MessageVO appendSystem(Long conversationId, String text);

    List<MessageVO> history(Long userId, Long conversationId, Long beforeSeq, int limit);

    List<MessageVO> sync(Long userId, Long conversationId, Long afterSeq, int limit);
}
