package com.loopflow.tenant.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.loopflow.tenant.entity.Tenant;

import java.util.List;

/**
 * 租户服务接口
 */
public interface TenantService extends IService<Tenant> {
    
    /**
     * 注册租户
     */
    Tenant registerTenant(String tenantName, String tenantCode, String industryTemplate, String adminPassword, 
                         String contactPerson, String contactPhone, String contactEmail);
    
    /**
     * 根据租户代码获取租户
     */
    Tenant getTenantByCode(String tenantCode);
    
    /**
     * 获取所有租户列表
     */
    List<Tenant> listTenants();
    
    /**
     * 更新租户
     */
    Tenant updateTenant(Tenant tenant);
    
    /**
     * 删除租户
     */
    boolean deleteTenant(String tenantId);
    
    /**
     * 激活租户
     */
    boolean activateTenant(String tenantCode);
    
    /**
     * 暂停租户
     */
    boolean suspendTenant(String tenantCode);
}
