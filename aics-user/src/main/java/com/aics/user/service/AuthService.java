package com.aics.user.service;

import com.aics.common.BizException;
import com.aics.user.dto.AuthResponse;
import com.aics.user.dto.LoginRequest;
import com.aics.user.dto.RegisterRequest;
import com.aics.user.entity.EnterpriseEntity;
import com.aics.user.entity.UserEntity;
import com.aics.user.mapper.EnterpriseMapper;
import com.aics.user.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final EnterpriseMapper enterpriseMapper;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(EnterpriseMapper enterpriseMapper,
                       UserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.enterpriseMapper = enterpriseMapper;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, request.username()));
        if (count > 0) {
            throw new BizException("用户名已存在");
        }

        EnterpriseEntity enterprise = new EnterpriseEntity();
        enterprise.setName(request.enterpriseName());
        enterprise.setCode("ENT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        enterprise.setStatus("ACTIVE");
        enterpriseMapper.insert(enterprise);

        UserEntity user = new UserEntity();
        user.setEnterpriseId(enterprise.getId());
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("ADMIN");
        user.setStatus("ACTIVE");
        userMapper.insert(user);
        return createAuthResponse(user, enterprise.getCode());
    }

    public AuthResponse login(LoginRequest request) {
        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, request.username()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BizException("用户名或密码错误");
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BizException(403, "账号已停用");
        }
        EnterpriseEntity enterprise = enterpriseMapper.selectById(user.getEnterpriseId());
        return createAuthResponse(user, enterprise.getCode());
    }

    private AuthResponse createAuthResponse(UserEntity user, String enterpriseCode) {
        String token = jwtService.createToken(user);
        return new AuthResponse(token, "Bearer", user.getId(), user.getEnterpriseId(),
                enterpriseCode, user.getUsername(), user.getRole());
    }
}
