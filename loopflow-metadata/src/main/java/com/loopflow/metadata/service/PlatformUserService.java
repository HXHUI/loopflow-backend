package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.loopflow.metadata.entity.PlatformUser;

/**
 * 平台用户服务接口
 */
public interface PlatformUserService extends IService<PlatformUser> {
    
    /**
     * 根据用户名查找用户
     */
    PlatformUser findByUsername(String username);
    
    /**
     * 验证用户密码
     */
    boolean validatePassword(String username, String password);
    
    /**
     * 更新最后登录信息
     */
    void updateLastLogin(String userId, String loginIp);
}
