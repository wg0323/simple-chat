package com.simplechat.server.friend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.friend.entity.FriendRequest;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 好友申请 Mapper。
 */
@Mapper
public interface FriendRequestMapper extends BaseMapper<FriendRequest> {

    @Update("UPDATE im_friend_request SET status = 1, update_time = #{now} "
            + "WHERE id = #{id} AND to_user_id = #{toUserId} AND status = 0")
    int accept(@Param("id") Long id, @Param("toUserId") Long toUserId,
               @Param("now") LocalDateTime now);

    @Update("UPDATE im_friend_request SET status = 2, update_time = #{now} "
            + "WHERE id = #{id} AND to_user_id = #{toUserId} AND status = 0")
    int reject(@Param("id") Long id, @Param("toUserId") Long toUserId,
               @Param("now") LocalDateTime now);
}
