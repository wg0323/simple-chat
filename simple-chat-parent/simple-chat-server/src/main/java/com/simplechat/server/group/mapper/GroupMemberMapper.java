package com.simplechat.server.group.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.group.entity.GroupMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * 群成员 Mapper。
 */
@Mapper
public interface GroupMemberMapper extends BaseMapper<GroupMember> {
}
