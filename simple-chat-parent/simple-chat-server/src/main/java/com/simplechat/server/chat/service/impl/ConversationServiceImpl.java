package com.simplechat.server.chat.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.chat.converter.MessageConverter;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.entity.ConversationMember;
import com.simplechat.server.chat.entity.Message;
import com.simplechat.server.chat.mapper.ConversationMapper;
import com.simplechat.server.chat.mapper.ConversationMemberMapper;
import com.simplechat.server.chat.mapper.MessageMapper;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.chat.vo.ConversationVO;
import com.simplechat.server.group.entity.ChatGroup;
import com.simplechat.server.group.mapper.ChatGroupMapper;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
import com.simplechat.server.ws.protocol.WsProtocol;
import com.simplechat.server.ws.service.WsEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 会话服务实现。
 */
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl extends ServiceImpl<ConversationMapper, Conversation>
        implements ConversationService {

    private static final int TYPE_SINGLE = 1;
    private static final int TYPE_GROUP = 2;
    private static final long ZERO = 0L;

    private final ConversationMemberMapper conversationMemberMapper;
    private final MessageMapper messageMapper;
    private final ChatGroupMapper chatGroupMapper;
    private final UserService userService;
    private final WsEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Conversation getOrCreateSingle(Long userId, Long peerUserId) {
        if (Objects.equals(userId, peerUserId)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能与自己创建会话");
        }
        User peer = userService.getById(peerUserId);
        if (peer == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        long low = Math.min(userId, peerUserId);
        long high = Math.max(userId, peerUserId);
        String key = "S:" + low + ":" + high;
        Conversation existing = getOne(new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getConversationKey, key));
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        Conversation conversation = new Conversation();
        conversation.setConversationKey(key);
        conversation.setType(TYPE_SINGLE);
        conversation.setUser1Id(low);
        conversation.setUser2Id(high);
        conversation.setLastSeq(ZERO);
        conversation.setCreateTime(now);
        conversation.setUpdateTime(now);
        if (!save(conversation)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "会话创建失败");
        }
        addMember(conversation.getId(), userId, now);
        addMember(conversation.getId(), peerUserId, now);
        eventPublisher.publishConversationChanged(conversation.getId(), WsProtocol.ACTION_CREATED,
                List.of(userId, peerUserId));
        return conversation;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Conversation createGroupConversation(Long groupId, List<Long> userIds) {
        String key = "G:" + groupId;
        Conversation existing = getOne(new LambdaQueryWrapper<Conversation>()
                .eq(Conversation::getConversationKey, key));
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        Conversation conversation = new Conversation();
        conversation.setConversationKey(key);
        conversation.setType(TYPE_GROUP);
        conversation.setGroupId(groupId);
        conversation.setLastSeq(ZERO);
        conversation.setCreateTime(now);
        conversation.setUpdateTime(now);
        if (!save(conversation)) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "群会话创建失败");
        }
        Set<Long> distinctUsers = userIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        for (Long userId : distinctUsers) {
            addMember(conversation.getId(), userId, now);
        }
        eventPublisher.publishConversationChanged(conversation.getId(), WsProtocol.ACTION_CREATED,
                distinctUsers);
        return conversation;
    }

    @Override
    public Conversation requireMember(Long userId, Long conversationId) {
        Conversation conversation = getById(conversationId);
        if (conversation == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "会话不存在");
        }
        if (getMember(conversationId, userId) == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "不是该会话成员");
        }
        return conversation;
    }

    @Override
    public ConversationMember getMember(Long conversationId, Long userId) {
        return conversationMemberMapper.selectOne(new LambdaQueryWrapper<ConversationMember>()
                .eq(ConversationMember::getConversationId, conversationId)
                .eq(ConversationMember::getUserId, userId));
    }

    @Override
    public ConversationVO getSingleVO(Long userId, Long peerUserId) {
        Conversation conversation = getOrCreateSingle(userId, peerUserId);
        ConversationMember member = getMember(conversation.getId(), userId);
        User peer = userService.getById(peerUserId);
        Message lastMessage = conversation.getLastMessageId() == null
                ? null : messageMapper.selectById(conversation.getLastMessageId());
        Map<Long, User> users = peer == null ? Map.of() : Map.of(peerUserId, peer);
        return buildVO(conversation, member, userId, users, Map.of(), lastMessage);
    }

    @Override
    public List<ConversationVO> listConversations(Long userId) {
        List<ConversationMember> members = conversationMemberMapper.selectList(
                new LambdaQueryWrapper<ConversationMember>()
                        .eq(ConversationMember::getUserId, userId));
        if (members.isEmpty()) {
            return List.of();
        }
        Map<Long, ConversationMember> memberMap = members.stream()
                .collect(Collectors.toMap(ConversationMember::getConversationId, Function.identity()));
        List<Conversation> conversations = listByIds(memberMap.keySet()).stream()
                .filter(conversation -> conversation.getLastMessageId() != null)
                .toList();
        if (conversations.isEmpty()) {
            return List.of();
        }

        Set<Long> peerIds = conversations.stream()
                .filter(conversation -> Objects.equals(TYPE_SINGLE, conversation.getType()))
                .map(conversation -> peerId(conversation, userId))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> groupIds = conversations.stream()
                .filter(conversation -> Objects.equals(TYPE_GROUP, conversation.getType()))
                .map(Conversation::getGroupId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> messageIds = conversations.stream()
                .map(Conversation::getLastMessageId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> users = peerIds.isEmpty() ? Map.of()
                : userService.listByIds(peerIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, ChatGroup> groups = groupIds.isEmpty() ? Map.of()
                : chatGroupMapper.selectByIds(groupIds).stream()
                .collect(Collectors.toMap(ChatGroup::getId, Function.identity()));
        Map<Long, Message> messages = messageIds.isEmpty() ? Map.of()
                : messageMapper.selectByIds(messageIds).stream()
                .collect(Collectors.toMap(Message::getId, Function.identity()));

        return conversations.stream()
                .map(conversation -> buildVO(conversation, memberMap.get(conversation.getId()), userId,
                        users, groups, messages.get(conversation.getLastMessageId())))
                .sorted(Comparator.comparing(ConversationVO::getLastMessageTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public void markRead(Long userId, Long conversationId, Long seq) {
        Conversation conversation = requireMember(userId, conversationId);
        if (seq == null || seq < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "seq 不能为负数");
        }
        long target = Math.min(seq, conversation.getLastSeq());
        conversationMemberMapper.markRead(conversationId, userId, target);
    }

    private void addMember(Long conversationId, Long userId, LocalDateTime now) {
        ConversationMember member = new ConversationMember();
        member.setConversationId(conversationId);
        member.setUserId(userId);
        member.setLastReadSeq(ZERO);
        member.setJoinSeq(ZERO);
        member.setCreateTime(now);
        member.setUpdateTime(now);
        conversationMemberMapper.insert(member);
    }

    private ConversationVO buildVO(Conversation conversation, ConversationMember member, Long currentUserId,
                                   Map<Long, User> users, Map<Long, ChatGroup> groups, Message lastMessage) {
        ConversationVO vo = new ConversationVO();
        vo.setId(conversation.getId());
        vo.setType(conversation.getType());
        vo.setLastSeq(conversation.getLastSeq());
        vo.setLastMessageTime(conversation.getLastMessageTime());
        vo.setLastReadSeq(member == null ? ZERO : member.getLastReadSeq());
        long lastSeq = conversation.getLastSeq() == null ? ZERO : conversation.getLastSeq();
        long lastRead = member == null || member.getLastReadSeq() == null ? ZERO : member.getLastReadSeq();
        long joinSeq = member == null || member.getJoinSeq() == null ? ZERO : member.getJoinSeq();
        vo.setUnread((int) Math.max(0, lastSeq - Math.max(lastRead, joinSeq)));
        if (lastMessage != null) {
            vo.setLastMessage(MessageConverter.toVO(lastMessage));
        }
        if (Objects.equals(TYPE_GROUP, conversation.getType())) {
            ChatGroup group = groups.get(conversation.getGroupId());
            if (group == null) {
                vo.setTitle("群聊");
            } else {
                vo.setTitle(group.getName());
                vo.setAvatarFileId(group.getAvatarFileId());
            }
            return vo;
        }
        Long peerId = peerId(conversation, currentUserId);
        User peer = peerId == null ? null : users.get(peerId);
        if (peer == null) {
            vo.setTitle("未知用户");
        } else {
            vo.setTitle(StringUtils.hasText(peer.getNickname()) ? peer.getNickname() : peer.getUsername());
            vo.setAvatarFileId(peer.getAvatarFileId());
        }
        return vo;
    }

    private Long peerId(Conversation conversation, Long currentUserId) {
        if (Objects.equals(conversation.getUser1Id(), currentUserId)) {
            return conversation.getUser2Id();
        }
        return conversation.getUser1Id();
    }
}
