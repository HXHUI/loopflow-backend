package com.loopflow.metadata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.loopflow.metadata.entity.PlatformUser;
import com.loopflow.metadata.mapper.PlatformUserMapper;
import com.loopflow.metadata.service.PlatformUserService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 平台用户服务实现
 */
@Service
public class PlatformUserServiceImpl extends ServiceImpl<PlatformUserMapper, PlatformUser> implements PlatformUserService {
    
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    
    @Override
    public PlatformUser findByUsername(String username) {
        QueryWrapper<PlatformUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("username", username);
        queryWrapper.eq("status", "ACTIVE");
        return getOne(queryWrapper);
    }
    
    @Override
    public boolean validatePassword(String username, String password) {
        PlatformUser user = findByUsername(username);
        if (user == null) {
            return false;
        }
        return passwordEncoder.matches(password, user.getPasswordHash());
    }
    
    @Override
    public void updateLastLogin(String userId, String loginIp) {
        PlatformUser user = getById(userId);
        if (user != null) {
            user.setLastLoginTime(LocalDateTime.now());
            user.setLastLoginIp(loginIp);
            updateById(user);
        }
    }
}
