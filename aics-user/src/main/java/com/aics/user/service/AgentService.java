package com.aics.user.service;

import com.aics.common.AuthContext;
import com.aics.common.BizException;
import com.aics.user.dto.AgentStatusRequest;
import com.aics.user.dto.AgentView;
import com.aics.user.dto.CreateAgentRequest;
import com.aics.user.entity.UserEntity;
import com.aics.user.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AgentService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AgentService(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AgentView> list() {
        return userMapper.selectList(new LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getEnterpriseId, AuthContext.get().enterpriseId())
                        .eq(UserEntity::getRole, "AGENT")
                        .orderByDesc(UserEntity::getId))
                .stream().map(AgentView::from).toList();
    }

    public AgentView create(CreateAgentRequest request) {
        if (userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, request.username())) > 0) {
            throw new BizException("用户名已存在");
        }
        UserEntity user = new UserEntity();
        user.setEnterpriseId(AuthContext.get().enterpriseId());
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("AGENT");
        user.setStatus(request.initialStatus());
        userMapper.insert(user);
        return AgentView.from(user);
    }

    public AgentView updateStatus(Long id, AgentStatusRequest request) {
        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getId, id)
                .eq(UserEntity::getEnterpriseId, AuthContext.get().enterpriseId())
                .eq(UserEntity::getRole, "AGENT"));
        if (user == null) {
            throw new BizException(404, "坐席不存在");
        }
        user.setStatus(request.status());
        userMapper.updateById(user);
        return AgentView.from(user);
    }
}
