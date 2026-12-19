package com.simplechat.server.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户。
 */
@Data
@ToString(exclude = "passwordHash")
@TableName("im_user")
public class User implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 用户 ID（雪花）。 */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 登录用户名（唯一，不区分大小写）。 */
    private String username;

    /** BCrypt 密码摘要。 */
    private String passwordHash;

    /** 昵称。 */
    private String nickname;

    /** 手机号（唯一，可为空）。 */
    private String phone;

    /** 头像文件 ID。 */
    private Long avatarFileId;

    /** 个性签名。 */
    private String signature;

    /** 个人二维码版本号，重置后旧二维码失效。 */
    private Integer friendQrVersion;

    /** 状态：0-正常，1-禁用。 */
    private Integer status;

    /** 逻辑删除：0-未删除，1-已删除。 */
    private Integer isDeleted;

    /** 创建时间。 */
    private LocalDateTime createTime;

    /** 更新时间。 */
    private LocalDateTime updateTime;
}
