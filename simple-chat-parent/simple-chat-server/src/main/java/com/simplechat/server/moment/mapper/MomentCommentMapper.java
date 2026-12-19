package com.simplechat.server.moment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.moment.entity.MomentComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 朋友圈动态评论 Mapper。
 */
@Mapper
public interface MomentCommentMapper extends BaseMapper<MomentComment> {

    @Update("UPDATE im_moment_comment SET is_deleted = 1, update_time = #{now} "
            + "WHERE id = #{commentId} AND user_id = #{userId} AND is_deleted = 0")
    int softDelete(@Param("commentId") Long commentId, @Param("userId") Long userId,
                   @Param("now") LocalDateTime now);

    /**
     * 批量查询每条动态最新若干条未删除评论，结果按 moment_id、id 升序返回。
     */
    @Select("<script>"
            + "SELECT id, moment_id, user_id, content, is_deleted, create_time, update_time FROM ("
            + "SELECT id, moment_id, user_id, content, is_deleted, create_time, update_time, "
            + "ROW_NUMBER() OVER (PARTITION BY moment_id ORDER BY id DESC) AS rn "
            + "FROM im_moment_comment WHERE is_deleted = 0 AND moment_id IN "
            + "<foreach collection='momentIds' item='momentId' open='(' separator=',' close=')'>"
            + "#{momentId}"
            + "</foreach>"
            + ") t WHERE rn &lt;= #{limit} ORDER BY moment_id, id"
            + "</script>")
    List<MomentComment> selectLatestPerMoment(@Param("momentIds") Collection<Long> momentIds,
                                             @Param("limit") int limit);
}
