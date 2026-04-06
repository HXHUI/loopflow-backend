package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.context.TenantContext;
import com.loopflow.metadata.entity.Tenant;
import com.loopflow.metadata.mapper.TenantMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 租户管理服务
 */
@Service
public class TenantService {
    
    @Autowired
    private TenantMapper tenantMapper;
    
    @Autowired
    private SchemaManagementService schemaManagementService;
    
    /**
     * 创建租户
     */
    public Tenant createTenant(String tenantName, String tenantCode, String industryTemplate) {
        // 检查租户代码是否已存在
        Tenant existingTenant = getTenantByCode(tenantCode);
        if (existingTenant != null) {
            throw new RuntimeException("租户代码已存在: " + tenantCode);
        }
        
        // 创建租户实体
        Tenant tenant = new Tenant();
        tenant.setId(UUID.randomUUID().toString());
        tenant.setTenantName(tenantName);
        tenant.setTenantCode(tenantCode);
        tenant.setIndustryTemplate(industryTemplate);
        tenant.setSchemaName("loopflow_" + tenantCode);
        tenant.setStatus("ACTIVE");
        tenant.setCreatedAt(LocalDateTime.now());
        tenant.setUpdatedAt(LocalDateTime.now());
        
        // 保存租户信息
        tenantMapper.insert(tenant);
        
        // 创建租户Schema
        try {
            schemaManagementService.createTenantSchema(tenantCode, industryTemplate);
        } catch (Exception e) {
            // 如果Schema创建失败，删除租户记录
            tenantMapper.deleteById(tenant.getId());
            throw new RuntimeException("创建租户Schema失败: " + e.getMessage(), e);
        }
        
        return tenant;
    }
    
    /**
     * 根据租户代码获取租户
     */
    public Tenant getTenantByCode(String tenantCode) {
        QueryWrapper<Tenant> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_code", tenantCode);
        return tenantMapper.selectOne(queryWrapper);
    }
    
    /**
     * 根据租户ID获取租户
     */
    public Tenant getTenantById(String tenantId) {
        return tenantMapper.selectById(tenantId);
    }
    
    /**
     * 获取所有租户
     */
    public List<Tenant> listTenants() {
        return tenantMapper.selectList(null);
    }
    
    /**
     * 更新租户信息
     */
    public Tenant updateTenant(Tenant tenant) {
        tenant.setUpdatedAt(LocalDateTime.now());
        tenantMapper.updateById(tenant);
        return tenant;
    }
    
    /**
     * 删除租户
     */
    public boolean deleteTenant(String tenantId) {
        Tenant tenant = getTenantById(tenantId);
        if (tenant == null) {
            return false;
        }
        
        try {
            // 删除租户Schema
            schemaManagementService.dropTenantSchema(tenant.getTenantCode());
            
            // 删除租户记录
            tenantMapper.deleteById(tenantId);
            
            return true;
        } catch (Exception e) {
            throw new RuntimeException("删除租户失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 根据租户代码获取租户上下文
     */
    public TenantContext getTenantContextByCode(String tenantCode) {
        Tenant tenant = getTenantByCode(tenantCode);
        if (tenant == null) {
            // 如果租户不存在，返回默认租户上下文
            return new TenantContext("default", "default", "默认租户", "loopflow_master", "general");
        }
        
        return new TenantContext(
            tenant.getId(),
            tenant.getTenantCode(),
            tenant.getTenantName(),
            tenant.getSchemaName(),
            tenant.getIndustryTemplate()
        );
    }
}
