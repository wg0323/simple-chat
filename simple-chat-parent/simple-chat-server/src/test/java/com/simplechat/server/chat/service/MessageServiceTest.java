package com.simplechat.server.chat.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simplechat.common.exception.BizException;
import com.simplechat.server.chat.dto.SendMessageRequest;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.entity.Message;
import com.simplechat.server.chat.mapper.ConversationMapper;
import com.simplechat.server.chat.mapper.ConversationMemberMapper;
import com.simplechat.server.chat.mapper.MessageMapper;
import com.simplechat.server.chat.service.impl.MessageServiceImpl;
import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.ws.service.WsEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消息服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private ConversationService conversationService;

    @Mock
    private ConversationMapper conversationMapper;

    @Mock
    private ConversationMemberMapper conversationMemberMapper;

    @Mock
    private MessageMapper messageMapper;

    @Mock
    private WsEventPublisher eventPublisher;

    private MessageServiceImpl messageService;

    @BeforeEach
    void setUp() {
        messageService = new MessageServiceImpl(conversationService, conversationMapper,
                conversationMemberMapper, new ObjectMapper(), eventPublisher);
        ReflectionTestUtils.setField(messageService, "baseMapper", messageMapper);
    }

    @Test
    void should_allocateSeqAndSave_when_newMessage() {
        Conversation conversation = new Conversation();
        conversation.setId(10L);
        conversation.setLastSeq(5L);
        when(conversationService.requireMember(1L, 10L)).thenReturn(conversation);
        when(messageMapper.selectOne(any(), eq(true))).thenReturn(null);
        when(conversationMapper.allocateSeq(eq(10L), anyLong(), any(LocalDateTime.class))).thenReturn(1);
        when(conversationMapper.lastInsertId()).thenReturn(6L);
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        SendMessageRequest request = request(1, "{\"text\":\"hi\"}", "client-1");
        MessageVO message = messageService.send(1L, request);

        assertEquals(10L, message.getConversationId());
        assertEquals(6L, message.getSeq());
        assertEquals(1L, message.getSenderId());
        verify(messageMapper).insert(any(Message.class));
        verify(eventPublisher).publishMessageNew(message);
    }

    @Test
    void should_returnExisting_when_clientMsgIdDuplicated() {
        Message existing = new Message();
        existing.setId(100L);
        existing.setConversationId(10L);
        existing.setSeq(3L);
        when(messageMapper.selectOne(any(), eq(true))).thenReturn(existing);

        MessageVO message = messageService.send(1L, request(1, "{\"text\":\"hi\"}", "client-1"));

        assertEquals(100L, message.getId());
        verify(conversationMapper, never()).allocateSeq(anyLong(), anyLong(), any(LocalDateTime.class));
    }

    @Test
    void should_rejectSystemType_when_clientSendsSystemMessage() {
        SendMessageRequest request = request(4, "{\"text\":\"system\"}", "client-1");

        BizException exception = assertThrows(BizException.class, () -> messageService.send(1L, request));
        assertEquals(40001, exception.getErrorCode().getCode());
    }

    @Test
    void should_createSystemMessage_when_appendSystem() {
        when(conversationMapper.allocateSeq(eq(10L), anyLong(), any(LocalDateTime.class))).thenReturn(1);
        when(conversationMapper.lastInsertId()).thenReturn(1L);
        when(messageMapper.insert(any(Message.class))).thenReturn(1);

        MessageVO message = messageService.appendSystem(10L, "群聊已创建");

        assertEquals(4, message.getType());
        assertEquals(0L, message.getSenderId());
        assertTrue(message.getContent().contains("群聊已创建"));
    }

    private SendMessageRequest request(int type, String content, String clientMsgId) {
        SendMessageRequest request = new SendMessageRequest();
        request.setConversationId(10L);
        request.setType(type);
        request.setContent(content);
        request.setClientMsgId(clientMsgId);
        return request;
    }
}
