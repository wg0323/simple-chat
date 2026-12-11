package com.simplechat.server.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.chat.entity.Message;
import org.apache.ibatis.annotations.Mapper;

/**
 * 消息 Mapper。
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
}
