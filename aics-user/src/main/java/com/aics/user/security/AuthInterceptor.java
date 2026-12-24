package com.aics.user.security;

import com.aics.common.AuthContext;
import com.aics.common.LoginUser;
import com.aics.common.Result;
import com.aics.user.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_USER_KEY = "AICS_LOGIN_USER";

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtService jwtService, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        LoginUser user = resolveSessionUser(request);
        if (user == null) {
            user = resolveTokenUser(request, response);
            if (user == null) {
                return false;
            }
        }
        AuthContext.set(user);

        if (handler instanceof HandlerMethod handlerMethod && !hasRequiredRole(handlerMethod, user)) {
            AuthContext.clear();
            writeError(response, 403, "没有操作权限");
            return false;
        }
        return true;
    }

    private LoginUser resolveSessionUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(SESSION_USER_KEY);
        return value instanceof LoginUser loginUser ? loginUser : null;
    }

    private LoginUser resolveTokenUser(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            writeError(response, 401, "请先登录");
            return null;
        }
        try {
            return jwtService.parseToken(authorization.substring(7));
        } catch (JwtException | IllegalArgumentException e) {
            writeError(response, 401, "登录状态无效或已过期");
            return null;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AuthContext.clear();
    }

    private boolean hasRequiredRole(HandlerMethod handlerMethod, LoginUser user) {
        RequireRole required = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (required == null) {
            required = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        return required == null || Arrays.asList(required.value()).contains(user.role());
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(status, message)));
    }
}
