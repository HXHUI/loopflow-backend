package com.loopflow.tenant.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.loopflow.tenant.entity.Tenant;
import com.loopflow.tenant.mapper.TenantMapper;
import com.loopflow.tenant.service.TenantService;
import com.loopflow.tenant.service.SchemaManagementService;
import com.loopflow.tenant.service.PlatformUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 租户服务实现类
 */
@Service
public class TenantServiceImpl extends ServiceImpl<TenantMapper, Tenant> implements TenantService {
    
    @Autowired
    private SchemaManagementService schemaManagementService;
    
    @Autowired
    private PlatformUserService platformUserService;
    
    @Override
    @Transactional
    public Tenant registerTenant(String tenantName, String tenantCode, String industryTemplate, String adminPassword, 
                                String contactPerson, String contactPhone, String contactEmail) {
        // 检查租户代码是否已存在
        QueryWrapper<Tenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_code", tenantCode);
        Tenant existingTenant = this.getOne(queryWrapper);
        if (existingTenant != null) {
            throw new RuntimeException("租户代码已存在: " + tenantCode);
        }
        
        // 检查Schema是否已存在
        if (schemaManagementService.schemaExists(tenantCode)) {
            throw new RuntimeException("租户Schema已存在: " + tenantCode);
        }
        
        // 创建新租户
        Tenant tenant = new Tenant();
        tenant.setTenantName(tenantName);
        tenant.setTenantCode(tenantCode);
        tenant.setIndustryTemplate(industryTemplate);
        // 规范化schema名称，使用SchemaManagementService的方法
        String schemaName = tenantCode.toLowerCase();
        if (!schemaName.startsWith("tenant_")) {
            schemaName = "tenant_" + schemaName;
        }
        tenant.setSchemaName(schemaName);
        tenant.setStatus("TRIAL");
        tenant.setContactPerson(contactPerson);
        tenant.setContactPhone(contactPhone);
        tenant.setContactEmail(contactEmail);
        tenant.setCreatedAt(LocalDateTime.now());
        tenant.setUpdatedAt(LocalDateTime.now());
        tenant.setCreatedBy("system");
        tenant.setUpdatedBy("system");
        tenant.setDeleted(0);
        
        // 保存租户信息
        this.save(tenant);
        
        // 创建租户Schema和初始化数据
        try {
            schemaManagementService.createTenantSchema(tenantCode, industryTemplate, contactPerson, contactEmail, contactPhone, adminPassword);
        } catch (Exception e) {
            // 如果Schema创建失败，删除租户记录
            this.removeById(tenant.getId());
            throw new RuntimeException("创建租户Schema失败: " + e.getMessage(), e);
        }
        
        // 创建平台管理员用户
        try {
            String adminUserId = platformUserService.createTenantAdminUser(
                tenantCode, 
                tenantName, 
                contactEmail, 
                contactPerson,
                contactPhone,
                adminPassword
            );
            // 可以将用户ID保存到租户记录中，用于后续关联
            tenant.setCreatedBy(adminUserId);
            this.updateById(tenant);
        } catch (Exception e) {
            // 如果平台用户创建失败，记录日志但不影响租户创建
            // 因为租户已经创建成功，只是缺少平台用户
            System.err.println("创建平台用户失败: " + e.getMessage());
        }
        
        return tenant;
    }
    
    @Override
    public Tenant getTenantByCode(String tenantCode) {
        QueryWrapper<Tenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_code", tenantCode);
        queryWrapper.eq("deleted", 0);
        return this.getOne(queryWrapper);
    }
    
    @Override
    public List<Tenant> listTenants() {
        QueryWrapper<Tenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("deleted", 0);
        return this.list(queryWrapper);
    }
    
    @Override
    public Tenant updateTenant(Tenant tenant) {
        tenant.setUpdatedAt(LocalDateTime.now());
        tenant.setUpdatedBy("system");
        this.updateById(tenant);
        return tenant;
    }
    
    @Override
    public boolean deleteTenant(String tenantId) {
        Tenant tenant = this.getById(tenantId);
        if (tenant != null) {
            try {
                // 删除租户Schema
                schemaManagementService.dropTenantSchema(tenant.getTenantCode());
                
                // 软删除租户记录
                tenant.setDeleted(1);
                tenant.setUpdatedAt(LocalDateTime.now());
                tenant.setUpdatedBy("system");
                return this.updateById(tenant);
            } catch (Exception e) {
                throw new RuntimeException("删除租户失败: " + e.getMessage(), e);
            }
        }
        return false;
    }
    
    @Override
    public boolean activateTenant(String tenantCode) {
        Tenant tenant = getTenantByCode(tenantCode);
        if (tenant != null) {
            tenant.setStatus("ACTIVE");
            tenant.setUpdatedAt(LocalDateTime.now());
            tenant.setUpdatedBy("system");
            return this.updateById(tenant);
        }
        return false;
    }
    
    @Override
    public boolean suspendTenant(String tenantCode) {
        Tenant tenant = getTenantByCode(tenantCode);
        if (tenant != null) {
            tenant.setStatus("SUSPENDED");
            tenant.setUpdatedAt(LocalDateTime.now());
            tenant.setUpdatedBy("system");
            return this.updateById(tenant);
        }
        return false;
    }
}
