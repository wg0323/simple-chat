package com.simplechat.server.group.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.simplechat.common.exception.BizException;
import com.simplechat.common.exception.ErrorCode;
import com.simplechat.server.chat.entity.Conversation;
import com.simplechat.server.chat.service.ConversationService;
import com.simplechat.server.chat.service.MessageService;
import com.simplechat.server.chat.vo.MessageVO;
import com.simplechat.server.group.dto.CreateGroupRequest;
import com.simplechat.server.group.entity.ChatGroup;
import com.simplechat.server.group.entity.GroupMember;
import com.simplechat.server.group.mapper.ChatGroupMapper;
import com.simplechat.server.group.mapper.GroupMemberMapper;
import com.simplechat.server.group.service.GroupService;
import com.simplechat.server.group.vo.GroupMemberVO;
import com.simplechat.server.group.vo.GroupVO;
import com.simplechat.server.user.entity.User;
import com.simplechat.server.user.service.UserService;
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
 * 群服务实现。
 */
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private static final int ROLE_MEMBER = 0;
    private static final int ROLE_OWNER = 1;
    private static final int MAX_MEMBER_COUNT = 200;

    private final ChatGroupMapper chatGroupMapper;
    private final GroupMemberMapper groupMemberMapper;
    private final UserService userService;
    private final ConversationService conversationService;
    private final MessageService messageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public GroupVO create(Long ownerId, CreateGroupRequest request) {
        String name = request.getName().trim();
        Set<Long> memberIds = request.getMemberIds().stream()
                .filter(Objects::nonNull)
                .filter(id -> !Objects.equals(id, ownerId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (memberIds.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "至少选择一位成员");
        }
        if (memberIds.size() + 1 > MAX_MEMBER_COUNT) {
            throw new BizException(ErrorCode.PARAM_INVALID, "群成员不能超过 200 人");
        }
        List<User> users = userService.listByIds(memberIds);
        if (users.size() != memberIds.size()) {
            throw new BizException(ErrorCode.NOT_FOUND, "部分成员不存在");
        }

        LocalDateTime now = LocalDateTime.now();
        ChatGroup group = new ChatGroup();
        group.setName(name);
        group.setOwnerId(ownerId);
        group.setMemberCount(memberIds.size() + 1);
        group.setIsDeleted(0);
        group.setCreateTime(now);
        group.setUpdateTime(now);
        if (chatGroupMapper.insert(group) == 0) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "群创建失败");
        }

        addMember(group.getId(), ownerId, ROLE_OWNER, now);
        for (Long memberId : memberIds) {
            addMember(group.getId(), memberId, ROLE_MEMBER, now);
        }

        List<Long> conversationMembers = new ArrayList<>();
        conversationMembers.add(ownerId);
        conversationMembers.addAll(memberIds);
        Conversation conversation = conversationService.createGroupConversation(
                group.getId(), conversationMembers);
        MessageVO systemMessage = messageService.appendSystem(conversation.getId(), "群聊已创建");
        conversationService.markRead(ownerId, conversation.getId(), systemMessage.getSeq());
        return detail(ownerId, group.getId());
    }

    @Override
    public GroupVO detail(Long userId, Long groupId) {
        ChatGroup group = chatGroupMapper.selectById(groupId);
        if (group == null || Integer.valueOf(1).equals(group.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND, "群不存在");
        }
        GroupMember self = groupMemberMapper.selectOne(new LambdaQueryWrapper<GroupMember>()
                .eq(GroupMember::getGroupId, groupId)
                .eq(GroupMember::getUserId, userId));
        if (self == null) {
            throw new BizException(ErrorCode.FORBIDDEN, "不是该群成员");
        }

        List<GroupMember> members = groupMemberMapper.selectList(
                new LambdaQueryWrapper<GroupMember>().eq(GroupMember::getGroupId, groupId));
        Set<Long> userIds = members.stream()
                .map(GroupMember::getUserId)
                .collect(Collectors.toSet());
        Map<Long, User> users = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));

        List<GroupMemberVO> memberVOs = members.stream()
                .map(member -> toVO(member, users.get(member.getUserId())))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(GroupMemberVO::getRole).reversed()
                        .thenComparing(GroupMemberVO::getNickname,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        GroupVO vo = new GroupVO();
        vo.setId(group.getId());
        vo.setName(group.getName());
        vo.setAvatarFileId(group.getAvatarFileId());
        vo.setOwnerId(group.getOwnerId());
        vo.setMemberCount(group.getMemberCount());
        vo.setCreateTime(group.getCreateTime());
        vo.setMembers(memberVOs);
        return vo;
    }

    private void addMember(Long groupId, Long userId, int role, LocalDateTime now) {
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setRole(role);
        member.setCreateTime(now);
        member.setUpdateTime(now);
        groupMemberMapper.insert(member);
    }

    private GroupMemberVO toVO(GroupMember member, User user) {
        if (user == null) {
            return null;
        }
        GroupMemberVO vo = new GroupMemberVO();
        vo.setUserId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(StringUtils.hasText(user.getNickname()) ? user.getNickname() : user.getUsername());
        vo.setAvatarFileId(user.getAvatarFileId());
        vo.setRole(member.getRole());
        return vo;
    }
}
