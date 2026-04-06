package com.loopflow.metadata.context;

/**
 * 租户上下文信息
 */
public class TenantContext {
    
    /**
     * 租户ID
     */
    private String tenantId;
    
    /**
     * 租户代码
     */
    private String tenantCode;
    
    /**
     * 租户名称
     */
    private String tenantName;
    
    /**
     * Schema名称
     */
    private String schemaName;
    
    /**
     * 行业模板
     */
    private String industryTemplate;
    
    public TenantContext() {}
    
    public TenantContext(String tenantId, String tenantCode, String tenantName, String schemaName, String industryTemplate) {
        this.tenantId = tenantId;
        this.tenantCode = tenantCode;
        this.tenantName = tenantName;
        this.schemaName = schemaName;
        this.industryTemplate = industryTemplate;
    }
    
    // Getters and Setters
    public String getTenantId() {
        return tenantId;
    }
    
    public void setTenantId(String tenantId) {
        this.tenantId = tenantId;
    }
    
    public String getTenantCode() {
        return tenantCode;
    }
    
    public void setTenantCode(String tenantCode) {
        this.tenantCode = tenantCode;
    }
    
    public String getTenantName() {
        return tenantName;
    }
    
    public void setTenantName(String tenantName) {
        this.tenantName = tenantName;
    }
    
    public String getSchemaName() {
        return schemaName;
    }
    
    public void setSchemaName(String schemaName) {
        this.schemaName = schemaName;
    }
    
    public String getIndustryTemplate() {
        return industryTemplate;
    }
    
    public void setIndustryTemplate(String industryTemplate) {
        this.industryTemplate = industryTemplate;
    }
    
    @Override
    public String toString() {
        return "TenantContext{" +
                "tenantId='" + tenantId + '\'' +
                ", tenantCode='" + tenantCode + '\'' +
                ", tenantName='" + tenantName + '\'' +
                ", schemaName='" + schemaName + '\'' +
                ", industryTemplate='" + industryTemplate + '\'' +
                '}';
    }
}
