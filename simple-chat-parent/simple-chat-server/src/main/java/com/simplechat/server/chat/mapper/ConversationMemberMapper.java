package com.simplechat.server.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.chat.entity.ConversationMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 会话成员 Mapper。
 */
@Mapper
public interface ConversationMemberMapper extends BaseMapper<ConversationMember> {

    @Update("UPDATE im_conversation_member SET last_read_seq = GREATEST(last_read_seq, #{seq}), "
            + "update_time = CURRENT_TIMESTAMP(3) "
            + "WHERE conversation_id = #{conversationId} AND user_id = #{userId}")
    int markRead(@Param("conversationId") Long conversationId,
                 @Param("userId") Long userId,
                 @Param("seq") Long seq);
}
