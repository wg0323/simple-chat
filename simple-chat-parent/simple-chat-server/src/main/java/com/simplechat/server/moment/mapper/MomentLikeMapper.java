package com.simplechat.server.moment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.moment.entity.MomentLike;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 朋友圈动态点赞 Mapper。
 */
@Mapper
public interface MomentLikeMapper extends BaseMapper<MomentLike> {

    @Insert("INSERT IGNORE INTO im_moment_like (id, moment_id, user_id, create_time, update_time) "
            + "VALUES (#{id}, #{momentId}, #{userId}, #{now}, #{now})")
    int insertIgnore(@Param("id") Long id, @Param("momentId") Long momentId,
                     @Param("userId") Long userId, @Param("now") LocalDateTime now);

    @Delete("DELETE FROM im_moment_like WHERE moment_id = #{momentId} AND user_id = #{userId}")
    int deleteByMomentAndUser(@Param("momentId") Long momentId, @Param("userId") Long userId);
}
