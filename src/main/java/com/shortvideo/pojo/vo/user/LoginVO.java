package com.shortvideo.pojo.vo.user;

import lombok.Data;

/**
 * 登录/注册成功后返回的数据
 */
@Data
public class LoginVO {
    private Long userId;
    private String token; // 老字段 等价accesstoken 兼容旧版本
    private Integer role;
    private String nickname;
    private String avatarUrl;
    private String accessToken; // 短命 token，随每个请求的 Authorization 头发送
    private String refreshToken; // 长命 token，只用来调 /api/user/refresh
    private Long expiresIn; //accessToken 有效时长（毫秒），前端想提前续期时可以用
}
