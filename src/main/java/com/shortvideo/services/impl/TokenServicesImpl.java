package com.shortvideo.services.impl;

import com.shortvideo.exceptionHandler.BusinessException;
import com.shortvideo.mapper.UserMapper;
import com.shortvideo.pojo.entity.UserHigh;
import com.shortvideo.pojo.vo.user.LoginVO;
import com.shortvideo.services.TokenServices;
import com.shortvideo.util.JwtUtil;
import com.shortvideo.util.RedisConstants;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class TokenServicesImpl implements TokenServices {
    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UserMapper userMapper;


    private String key(Long userId,String jti){
        return RedisConstants.AUTH_REFRESH_PREFIX + userId + ":"+jti;
    }

    // 生成一枚 refreshToken，并在 Redis 登记它的 jti
    @Override
    public String createRefreshToken(Long userId, String username) {
        String token = jwtUtil.generateRefreshToken(userId,username);
        String jti = jwtUtil.parseToken(token).getId();
        try{
            stringRedisTemplate.opsForValue().set(key(userId,jti),"1",jwtUtil.getRefreshExpiration(), TimeUnit.MILLISECONDS);
        }catch (Exception e){
            // Redis 挂了不能让用户登不进来：照发，续期时降级成"只验签名"
            log.warn("[auth] refreshToken 登记失败（Redis 不可用），已降级 userId={}", userId, e);
        }
        return token;
    }

    @Override
    public LoginVO refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtUtil.parseToken(refreshToken);
        }catch (Exception e){
            throw new BusinessException("登录已失效，请重新登录");
        }
        //  只接受 refresh 类型的 token（拿 accessToken 来续期是错的）
        if(!JwtUtil.TYPE_REFRESH.equals(jwtUtil.getType(claims))){
            throw new BusinessException("登录已失效，请重新登录");
        }
        Long userId = Long.parseLong(claims.getSubject());
        String jti = claims.getId();

        // 白名单校验+一次性使用 能删掉说明没用过 删不掉就是被撤销或重放
        try {
            Boolean removed = stringRedisTemplate.delete(key(userId,jti));
            if(!Boolean.TRUE.equals(removed)){
                throw new BusinessException("登录已失效，请重新登录");
            }
        }catch (BusinessException e){
            throw e;
        }catch (Exception e){
            log.warn("[auth] 续期时 Redis 不可用，降级为只验签名 userId={}", userId, e);
        }
        UserHigh userHigh = userMapper.findByUserId(userId);
        if(userHigh == null){
            throw new BusinessException("用户不存在");
        }
        String accessToken = jwtUtil.generateAccessToken(userId,userHigh.getUsername());
        String newRefresh = createRefreshToken(userId, userHigh.getUsername());

        LoginVO vo = new LoginVO();
        vo.setUserId(userId);
        vo.setToken(accessToken); // 兼容旧版本
        vo.setAccessToken(accessToken);
        vo.setRefreshToken(newRefresh);
        vo.setExpiresIn(jwtUtil.getAccessExpiration());
        vo.setRole(userHigh.getRole());
        vo.setNickname(userHigh.getNickname());
        vo.setAvatarUrl(userHigh.getAvatarUrl());
        return vo;
    }

    // 撤销 退出登录 撤销这一个refreshToken accessToken让它自然过期(时间短)
    @Override
    public void revoke(String refreshToken) {
        try {
            Claims claims = jwtUtil.parseToken(refreshToken);
            stringRedisTemplate.delete(key(Long.parseLong(claims.getSubject()), claims.getId()));
        }catch (Exception e){
            // 撤销失败无所谓：这枚 token 到点自己会失效
        }
    }

    // 撤销所有 token 改密码 封号使用
    @Override
    public void revokeAll(Long userId) {
        try {
            Set<String> keys = stringRedisTemplate.keys(RedisConstants.AUTH_REFRESH_PREFIX + userId + ":*");
            if(keys != null && !keys.isEmpty()){
                stringRedisTemplate.delete(keys);
            }
        }catch (Exception e){
            log.warn("[auth] 撤销全部 refreshToken 失败 userId={}", userId, e);
        }
    }
}
