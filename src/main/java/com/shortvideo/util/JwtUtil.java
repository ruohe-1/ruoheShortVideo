package com.shortvideo.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    //token类型：拦截器只认access 刷新接口只认refresh 防止拿 refresh 当 access 用
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration:604800000}")
    private long legacyExpiration;

    @Value("${jwt.access-expiration:1800000}")
    private long accessExpiration;

    @Value("${jwt.refresh-expiration:2592000000}")
    private long refreshExpiration;


    // 获取密钥
    private  SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }


    // accessToken: 短命 token，用于日常请求验证
    public String generateAccessToken(Long userId,String username){
        Date now = new Date();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("username",username)
                .claim("typ",TYPE_ACCESS)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessExpiration)) // 过期时间
                .signWith(getKey())
                .compact();
    }

    // refreshToken: 长命 token，用于刷新 accessToken
    //  jti 必须唯一 —— 后端靠它做"一次一换"，同一个 refreshToken 不能重复使用
    public String generateRefreshToken(Long userId,String username){
        Date now = new Date();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("username",username)
                .claim("typ",TYPE_REFRESH)
                .id(UUID.randomUUID().toString().replace("-", ""))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + refreshExpiration)) // 过期时间
                .signWith(getKey())
                .compact();
    }
    /**
     * 生成 Token (老入口 等价与accessToken) 还有地方在调
     */
    public String generateToken(Long userId, String username) {
//        Date now = new Date();
//        Date expireDate = new Date(now.getTime() + legacyExpiration);
//
//        return Jwts.builder()
//                .subject(userId.toString())
//                .claim("username", username)
//                .issuedAt(now)
//                .expiration(expireDate)
//                .signWith(getKey())
//                .compact();
        return generateAccessToken(userId, username);
    }

    /**
     * 从 Token 中解析用户 ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = parseToken(token);
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 校验 Token 是否有效
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // 从载荷中获取类型 是access还是refresh
    public String getType(Claims claims){
        return claims.get("typ",String.class);
    }

    // 从载荷中获取类型是昵称
    public String getUsername(Claims claims){
        String name = claims.get("username",String.class);
        return name == null ? "": name;
    }

    // 获取accessToken 刷新时间
    public long getAccessExpiration(){
        return accessExpiration;
    }
    // 获取refreshToken 刷新时间
    public long getRefreshExpiration(){
        return refreshExpiration;
    }
}
