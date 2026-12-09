package com.shortvideo.interceptor;

import com.shortvideo.util.JwtUtil;
import com.shortvideo.util.RedisCacheUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.shortvideo.util.CurrentHolderUtil;

import java.util.concurrent.TimeUnit;

@Component
public class JwtInterceptor implements HandlerInterceptor {



    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 放行 OPTIONS 预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(401);
            return false;
        }

        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            response.setStatus(401);
            return false;
        }
        Claims claims;
        try {
            claims = jwtUtil.parseToken(token);
        }catch (Exception e){
            response.setStatus(401);
            return false;
        }
        // 只认 accessToken：refreshToken 只能拿去 /api/user/refresh 换新的
        if(!JwtUtil.TYPE_ACCESS.equals(jwtUtil.getType(claims))){
            response.setStatus(401);
            return false;
        }

        // 将用户 ID 存入 ThreadLocal，Controller 中可获取
        Long userId = jwtUtil.getUserIdFromToken(token);
        CurrentHolderUtil.setCurrent((userId));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        CurrentHolderUtil.removeCurrent();
    }
}
