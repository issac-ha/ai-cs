package com.aics.user.service;

import com.aics.common.BizException;
import com.aics.user.dto.AuthResponse;
import com.aics.user.dto.LoginRequest;
import com.aics.user.dto.RegisterRequest;
import com.aics.user.entity.EnterpriseEntity;
import com.aics.user.entity.UserEntity;
import com.aics.user.mapper.EnterpriseMapper;
import com.aics.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private EnterpriseMapper enterpriseMapper;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @InjectMocks
    private AuthService authService;

    @Test
    void shouldRegisterEnterpriseAdmin() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(jwtService.createToken(any())).thenReturn("jwt-token");
        doAnswer(invocation -> {
            invocation.getArgument(0, EnterpriseEntity.class).setId(1L);
            return 1;
        }).when(enterpriseMapper).insert(any(EnterpriseEntity.class));
        doAnswer(invocation -> {
            invocation.getArgument(0, UserEntity.class).setId(2L);
            return 1;
        }).when(userMapper).insert(any(UserEntity.class));

        AuthResponse response = authService.register(
                new RegisterRequest("测试企业", "admin", "password123"));

        assertEquals("jwt-token", response.token());
        assertEquals(2L, response.userId());
        assertEquals(1L, response.enterpriseId());
        assertEquals("ENT-", response.enterpriseCode().substring(0, 4));
        assertEquals("ADMIN", response.role());
    }

    @Test
    void shouldRejectWrongPassword() {
        UserEntity user = new UserEntity();
        user.setUsername("admin");
        user.setPassword("encoded-password");
        user.setStatus("ACTIVE");
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> authService.login(new LoginRequest("admin", "wrong-password")));

        assertEquals("用户名或密码错误", exception.getMessage());
    }
}
