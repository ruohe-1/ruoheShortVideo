package com.shortvideo.pojo.dto.user;


import lombok.Data;

// 续期请求参数/退出登录的请求参数
@Data
public class RefreshTokenDTO {
    private String refreshToken;
}
