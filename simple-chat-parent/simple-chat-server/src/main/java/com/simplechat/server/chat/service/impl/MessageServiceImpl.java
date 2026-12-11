package com.simplechat.server.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.chat.converter.MessageConverter;
import com.simplechat.server.chat.dto.SendMessageRequest;
import com.simplechat.server.chat.entity.Message;
import com.simplechat.server.chat.mapper.ConversationMapper;
import com.simplechat.server.chat.mapper.ConversationMemberMapper;
import com.simplechat.server.chat.mapper.MessageMapper;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.chat.service.MessageService;
import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 消息服务实现。
 */
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private static final int TYPE_TEXT = 1;
    private static final int TYPE_IMAGE = 2;
    private static final int TYPE_VOICE = 3;
    private static final int TYPE_SYSTEM = 4;
    private static final int MAX_CONTENT_LENGTH = 4000;
    private static final int DEFAULT_HISTORY_LIMIT = 50;
    private static final int MAX_HISTORY_LIMIT = 100;
    private static final int MAX_SYNC_LIMIT = 200;
    private static final long SYSTEM_SENDER_ID = 0L;

    private final ConversationService conversationService;
    private final ConversationMapper conversationMapper;
    private final ConversationMemberMapper conversationMemberMapper;
    private final ObjectMapper objectMapper;
    private final WsEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MessageVO send(Long senderId, SendMessageRequest request) {
        validate(request);
        conversationService.requireMember(senderId, request.getConversationId());

        Message existing = getOne(new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, request.getConversationId())
                .eq(Message::getSenderId, senderId)
                .eq(Message::getClientMsgId, request.getClientMsgId()));
        if (existing != null) {
            return MessageConverter.toVO(existing);
        }

        long messageId = IdWorker.getId();
        LocalDateTime now = LocalDateTime.now();
        int updated = conversationMapper.allocateSeq(request.getConversationId(), messageId, now);
        if (updated == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        long seq = conversationMapper.lastInsertId();
        if (seq <= 0) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "消息序号分配失败");
        }

        Message message = new Message();
        message.setId(messageId);
        message.setConversationId(request.getConversationId());
        message.setSeq(seq);
        message.setSenderId(senderId);
        message.setType(request.getType());
        message.setContent(request.getContent());
        message.setClientMsgId(request.getClientMsgId());
        message.setStatus(0);
        message.setCreateTime(now);
        message.setUpdateTime(now);
        if (!save(message)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "消息保存失败");
        }
        conversationMemberMapper.markRead(request.getConversationId(), senderId, seq);
        MessageVO vo = MessageConverter.toVO(message);
        eventPublisher.publishMessageNew(vo);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MessageVO appendSystem(Long conversationId, String text) {
        String content;
        try {
            content = objectMapper.writeValueAsString(Map.of("text", text));
        } catch (JsonProcessingException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "系统消息生成失败");
        }
        long messageId = IdWorker.getId();
        LocalDateTime now = LocalDateTime.now();
        int updated = conversationMapper.allocateSeq(conversationId, messageId, now);
        if (updated == 0) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        long seq = conversationMapper.lastInsertId();
        if (seq <= 0) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "消息序号分配失败");
        }
        Message message = new Message();
        message.setId(messageId);
        message.setConversationId(conversationId);
        message.setSeq(seq);
        message.setSenderId(SYSTEM_SENDER_ID);
        message.setType(TYPE_SYSTEM);
        message.setContent(content);
        message.setStatus(0);
        message.setCreateTime(now);
        message.setUpdateTime(now);
        if (!save(message)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "系统消息保存失败");
        }
        MessageVO vo = MessageConverter.toVO(message);
        eventPublisher.publishMessageNew(vo);
        return vo;
    }

    @Override
    public List<MessageVO> history(Long userId, Long conversationId, Long beforeSeq, int limit) {
        conversationService.requireMember(userId, conversationId);
        int size = Math.max(1, Math.min(limit <= 0 ? DEFAULT_HISTORY_LIMIT : limit, MAX_HISTORY_LIMIT));
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId);
        if (beforeSeq != null) {
            wrapper.lt(Message::getSeq, beforeSeq);
        }
        wrapper.orderByDesc(Message::getSeq).last("LIMIT " + size);
        List<Message> messages = new ArrayList<>(list(wrapper));
        Collections.reverse(messages);
        return messages.stream().map(MessageConverter::toVO).toList();
    }

    @Override
    public List<MessageVO> sync(Long userId, Long conversationId, Long afterSeq, int limit) {
        conversationService.requireMember(userId, conversationId);
        int size = Math.max(1, Math.min(limit <= 0 ? MAX_SYNC_LIMIT : limit, MAX_SYNC_LIMIT));
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<Message>()
                .eq(Message::getConversationId, conversationId)
                .gt(Message::getSeq, afterSeq == null ? 0L : afterSeq)
                .orderByAsc(Message::getSeq)
                .last("LIMIT " + size);
        return list(wrapper).stream().map(MessageConverter::toVO).toList();
    }

    private void validate(SendMessageRequest request) {
        if (request.getType() == null
                || (request.getType() != TYPE_TEXT
                && request.getType() != TYPE_IMAGE
                && request.getType() != TYPE_VOICE)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息类型仅支持 1-文本、2-图片、3-语音");
        }
        if (request.getContent() == null || request.getContent().length() > MAX_CONTENT_LENGTH) {
            throw new BizException(ErrorCode.PARAM_INVALID, "消息内容为空或过长");
        }
    }
}
