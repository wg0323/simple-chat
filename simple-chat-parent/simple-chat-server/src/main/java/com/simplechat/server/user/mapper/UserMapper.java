package com.simplechat.server.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.simplechat.server.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 用户 Mapper。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    @Update("UPDATE im_user SET friend_qr_version = friend_qr_version + 1, update_time = NOW(3) "
            + "WHERE id = #{userId}")
    int incrementFriendQrVersion(@Param("userId") Long userId);
}
