package com.shortvideo.services;

import com.shortvideo.pojo.vo.user.LoginVO;

public interface TokenServices {

    // 生成一枚 refreshToken，并在 Redis 登记它的 jti
    String createRefreshToken(Long userId, String username);

    // 用refreshToken换一对新的token 旧的立即作废
    LoginVO refresh(String refreshToken);

    // 退出登录 撤销这一个refreshToken accessToken让它自然过期(时间短)
    void revoke(String refreshToken);

    // 全部撤销 （改密码 封号使用）
    void revokeAll(Long userId);

}
