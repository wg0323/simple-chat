package com.simplechat.server.friend.service;

import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.friend.dto.SendFriendRequestRequest;
import com.simplechat.server.friend.entity.FriendRequest;
import com.simplechat.server.friend.mapper.FriendRequestMapper;
import com.simplechat.server.friend.mapper.FriendshipMapper;
import com.simplechat.server.friend.service.impl.FriendServiceImpl;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.ws.service.WsEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 好友服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class FriendServiceTest {

    @Mock
    private FriendRequestMapper friendRequestMapper;

    @Mock
    private FriendshipMapper friendshipMapper;

    @Mock
    private UserService userService;

    @Mock
    private ConversationService conversationService;

    @Mock
    private WsEventPublisher eventPublisher;

    private FriendServiceImpl friendService;

    @BeforeEach
    void setUp() {
        friendService = new FriendServiceImpl(friendRequestMapper, friendshipMapper,
                userService, conversationService, eventPublisher);
    }

    @Test
    void should_rejectSelfRequest_when_addSelf() {
        SendFriendRequestRequest request = new SendFriendRequestRequest();
        request.setToUserId(1L);

        BizException exception = assertThrows(BizException.class,
                () -> friendService.sendRequest(1L, request));

        assertEquals(ErrorCode.PARAM_INVALID, exception.getErrorCode());
    }

    @Test
    void should_rejectDuplicate_when_pendingRequestExists() {
        SendFriendRequestRequest request = new SendFriendRequestRequest();
        request.setToUserId(2L);
        User target = new User();
        target.setId(2L);
        FriendRequest pending = new FriendRequest();
        pending.setId(10L);
        pending.setStatus(0);
        when(userService.getById(2L)).thenReturn(target);
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(null, pending);

        BizException exception = assertThrows(BizException.class,
                () -> friendService.sendRequest(1L, request));

        assertEquals(ErrorCode.CONFLICT, exception.getErrorCode());
    }

    @Test
    void should_createTwoFriendshipsAndConversation_when_accept() {
        FriendRequest request = new FriendRequest();
        request.setId(10L);
        request.setFromUserId(1L);
        request.setToUserId(2L);
        when(friendRequestMapper.accept(anyLong(), anyLong(), any(LocalDateTime.class))).thenReturn(1);
        when(friendRequestMapper.selectById(10L)).thenReturn(request);
        when(friendshipMapper.insertIgnore(anyLong(), anyLong(), anyLong(), anyString(),
                any(LocalDateTime.class))).thenReturn(1);
        when(conversationService.getOrCreateSingle(2L, 1L)).thenReturn(new Conversation());

        friendService.accept(2L, 10L);

        verify(friendshipMapper, times(2)).insertIgnore(anyLong(), anyLong(), anyLong(),
                anyString(), any(LocalDateTime.class));
        verify(conversationService).getOrCreateSingle(2L, 1L);
    }
}
