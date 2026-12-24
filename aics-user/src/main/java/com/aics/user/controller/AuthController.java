package com.aics.user.controller;

import com.aics.common.AuthContext;
import com.aics.common.LoginUser;
import com.aics.common.Result;import com.aics.user.dto.AuthResponse;
import com.aics.user.dto.LoginRequest;
import com.aics.user.dto.RegisterRequest;
import com.aics.user.service.AuthService;
import com.aics.user.security.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public Result<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                         HttpServletRequest httpRequest) {
        AuthResponse response = authService.register(request);
        establishSession(httpRequest, response);
        return Result.success(response);
    }

    @PostMapping("/login")
    public Result<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                      HttpServletRequest httpRequest) {
        AuthResponse response = authService.login(request);
        establishSession(httpRequest, response);
        return Result.success(response);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.success(null);
    }

    @GetMapping("/me")
    public Result<LoginUser> me() {
        return Result.success(AuthContext.get());
    }

    private void establishSession(HttpServletRequest request, AuthResponse response) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(AuthInterceptor.SESSION_USER_KEY,
                new LoginUser(response.userId(), response.enterpriseId(),
                        response.username(), response.role()));
    }
}
