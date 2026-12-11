package com.simplechat.server.group.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.group.entity.ChatGroup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 群 Mapper。
 */
@Mapper
public interface ChatGroupMapper extends BaseMapper<ChatGroup> {
}
