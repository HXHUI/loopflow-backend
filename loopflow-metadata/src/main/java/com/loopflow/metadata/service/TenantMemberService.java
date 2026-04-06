package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.loopflow.metadata.entity.TenantMember;

/**
 * 租户成员服务接口
 */
public interface TenantMemberService extends IService<TenantMember> {
    
    /**
     * 根据租户ID查找成员列表
     */
    java.util.List<TenantMember> findByTenantId(String tenantId);
    
    /**
     * 根据用户ID查找租户列表
     */
    java.util.List<TenantMember> findByUserId(String userId);
    
    /**
     * 添加用户到租户
     */
    boolean addUserToTenant(String tenantId, String userId, String role);
    
    /**
     * 从租户中移除用户
     */
    boolean removeUserFromTenant(String tenantId, String userId);
}
