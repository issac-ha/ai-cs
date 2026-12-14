package com.aics.user.service;

import com.aics.common.AuthContext;
import com.aics.common.LoginUser;
import com.aics.user.dto.AgentStatusRequest;
import com.aics.user.dto.AgentView;
import com.aics.user.dto.CreateAgentRequest;
import com.aics.user.entity.UserEntity;
import com.aics.user.mapper.UserMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentServiceTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AgentService agentService;

    @BeforeEach
    void setContext() {
        AuthContext.set(new LoginUser(1L, 3L, "admin", "ADMIN"));
    }

    @AfterEach
    void clearContext() {
        AuthContext.clear();
    }

    @Test
    void shouldCreateAgentInsideCurrentEnterprise() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");

        AgentView view = agentService.create(new CreateAgentRequest("agent1", "password123", null));

        assertEquals("agent1", view.username());
        assertEquals("AGENT", view.role());
        assertEquals("ACTIVE", view.status());
        verify(userMapper).insert(any(UserEntity.class));
    }

    @Test
    void shouldDisableAgent() {
        UserEntity agent = new UserEntity();
        agent.setId(8L);
        agent.setEnterpriseId(3L);
        agent.setUsername("agent1");
        agent.setRole("AGENT");
        agent.setStatus("ACTIVE");
        when(userMapper.selectOne(any())).thenReturn(agent);

        AgentView view = agentService.updateStatus(8L, new AgentStatusRequest("DISABLED"));

        assertEquals("DISABLED", view.status());
        verify(userMapper).updateById(agent);
    }
}
