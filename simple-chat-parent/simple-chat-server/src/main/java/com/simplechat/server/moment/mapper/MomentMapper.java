package com.simplechat.server.moment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.moment.entity.Moment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 朋友圈动态 Mapper。
 */
@Mapper
public interface MomentMapper extends BaseMapper<Moment> {

    @Update("UPDATE im_moment SET like_count = like_count + 1, update_time = #{now} "
            + "WHERE id = #{momentId} AND is_deleted = 0")
    int incrementLikeCount(@Param("momentId") Long momentId, @Param("now") LocalDateTime now);

    @Update("UPDATE im_moment SET like_count = IF(like_count > 0, like_count - 1, 0), update_time = #{now} "
            + "WHERE id = #{momentId} AND is_deleted = 0")
    int decrementLikeCount(@Param("momentId") Long momentId, @Param("now") LocalDateTime now);

    @Update("UPDATE im_moment SET comment_count = comment_count + 1, update_time = #{now} "
            + "WHERE id = #{momentId} AND is_deleted = 0")
    int incrementCommentCount(@Param("momentId") Long momentId, @Param("now") LocalDateTime now);

    @Update("UPDATE im_moment SET comment_count = IF(comment_count > 0, comment_count - 1, 0), update_time = #{now} "
            + "WHERE id = #{momentId} AND is_deleted = 0")
    int decrementCommentCount(@Param("momentId") Long momentId, @Param("now") LocalDateTime now);

    @Update("UPDATE im_moment SET is_deleted = 1, update_time = #{now} "
            + "WHERE id = #{momentId} AND user_id = #{userId} AND is_deleted = 0")
    int softDelete(@Param("momentId") Long momentId, @Param("userId") Long userId,
                   @Param("now") LocalDateTime now);
}
