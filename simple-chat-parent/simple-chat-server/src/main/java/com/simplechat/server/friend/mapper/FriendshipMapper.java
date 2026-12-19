package com.simplechat.server.friend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.friend.entity.Friendship;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 好友关系 Mapper。
 */
@Mapper
public interface FriendshipMapper extends BaseMapper<Friendship> {

    @Insert("INSERT IGNORE INTO im_friendship (id, user_id, friend_id, remark, create_time, update_time) "
            + "VALUES (#{id}, #{userId}, #{friendId}, #{remark}, #{now}, #{now})")
    int insertIgnore(@Param("id") Long id, @Param("userId") Long userId,
                     @Param("friendId") Long friendId, @Param("remark") String remark,
                     @Param("now") LocalDateTime now);

    @Select("SELECT friend_id FROM im_friendship WHERE user_id = #{userId}")
    List<Long> selectFriendIds(@Param("userId") Long userId);
}
