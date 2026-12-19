package com.simplechat.server.friend.service;

import com.simplechat.server.friend.dto.FriendRelationResult;
import com.simplechat.server.friend.entity.FriendRequest;
import com.simplechat.server.friend.enums.FriendRelation;
import com.simplechat.server.friend.mapper.FriendRequestMapper;
import com.simplechat.server.friend.mapper.FriendshipMapper;
import com.simplechat.server.friend.service.impl.FriendRelationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 好友关系解析服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class FriendRelationServiceTest {

    @Mock
    private FriendRequestMapper friendRequestMapper;

    @Mock
    private FriendshipMapper friendshipMapper;

    private FriendRelationServiceImpl relationService;

    @BeforeEach
    void setUp() {
        relationService = new FriendRelationServiceImpl(friendRequestMapper, friendshipMapper);
    }

    @Test
    void should_returnSelf_when_targetIsCurrentUser() {
        FriendRelationResult result = relationService.resolve(1L, 1L);

        assertEquals(FriendRelation.SELF, result.getRelation());
        assertNull(result.getPendingRequestId());
    }

    @Test
    void should_returnFriend_when_friendshipExists() {
        when(friendshipMapper.selectCount(any())).thenReturn(1L);

        FriendRelationResult result = relationService.resolve(1L, 2L);

        assertEquals(FriendRelation.FRIEND, result.getRelation());
        assertNull(result.getPendingRequestId());
    }

    @Test
    void should_returnRequested_when_outgoingPendingExists() {
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(pending(10L));

        FriendRelationResult result = relationService.resolve(1L, 2L);

        assertEquals(FriendRelation.REQUESTED, result.getRelation());
        assertEquals(Long.valueOf(10L), result.getPendingRequestId());
    }

    @Test
    void should_returnIncoming_when_incomingPendingExists() {
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(null, pending(20L));

        FriendRelationResult result = relationService.resolve(1L, 2L);

        assertEquals(FriendRelation.INCOMING, result.getRelation());
        assertEquals(Long.valueOf(20L), result.getPendingRequestId());
    }

    @Test
    void should_returnNone_when_noRelation() {
        when(friendshipMapper.selectCount(any())).thenReturn(0L);
        when(friendRequestMapper.selectOne(any())).thenReturn(null);

        FriendRelationResult result = relationService.resolve(1L, 2L);

        assertEquals(FriendRelation.NONE, result.getRelation());
        assertNull(result.getPendingRequestId());
    }

    private FriendRequest pending(Long id) {
        FriendRequest request = new FriendRequest();
        request.setId(id);
        request.setStatus(0);
        return request;
    }
}
