package com.loopflow.metadata.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Schema管理服务
 */
@Service
public class SchemaManagementService {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @Autowired
    private IndustryTemplateService industryTemplateService;
    
    /**
     * 创建租户Schema
     */
    public void createTenantSchema(String tenantCode, String industryTemplate) {
        String schemaName = "loopflow_" + tenantCode;
        
        // 创建Schema
        String createSchemaSql = "CREATE SCHEMA IF NOT EXISTS `" + schemaName + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci";
        jdbcTemplate.execute(createSchemaSql);
        
        // 调用存储过程创建租户
        String callProcedureSql = "CALL CreateTenant(?, ?, ?)";
        jdbcTemplate.update(callProcedureSql, tenantCode, tenantCode, industryTemplate);
        
        // 根据行业模板初始化租户数据
        initTenantData(tenantCode, industryTemplate);
    }
    
    /**
     * 根据行业模板初始化租户数据
     */
    public void initTenantData(String tenantCode, String industryTemplate) {
        // 这里可以根据行业模板复制模板数据到租户Schema
        // 具体实现需要根据业务需求来完善
        // 例如：复制对象定义、属性定义、表单配置等
    }
    
    /**
     * 删除租户Schema
     */
    public void dropTenantSchema(String tenantCode) {
        String schemaName = "loopflow_" + tenantCode;
        
        // 删除Schema
        String dropSchemaSql = "DROP SCHEMA IF EXISTS `" + schemaName + "`";
        jdbcTemplate.execute(dropSchemaSql);
    }
    
    /**
     * 检查Schema是否存在
     */
    public boolean schemaExists(String tenantCode) {
        String schemaName = "loopflow_" + tenantCode;
        String checkSql = "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, schemaName);
        return count != null && count > 0;
    }
}
