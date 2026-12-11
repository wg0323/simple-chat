package com.simplechat.server.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.chat.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 会话 Mapper。
 */
@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {

    @Update("UPDATE im_conversation SET last_seq = LAST_INSERT_ID(last_seq + 1), "
            + "last_message_id = #{lastMessageId}, last_message_time = #{now} "
            + "WHERE id = #{conversationId}")
    int allocateSeq(@Param("conversationId") Long conversationId,
                    @Param("lastMessageId") Long lastMessageId,
                    @Param("now") LocalDateTime now);

    @Select("SELECT LAST_INSERT_ID()")
    long lastInsertId();
}
