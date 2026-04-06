package com.loopflow.businessdata.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

/**
 * Schema 初始化服务
 * 在应用启动时创建必要的表结构
 */
@Service
public class SchemaInitService {
    
    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @PostConstruct
    public void initTables() {
        // 注意：这个表应该在每个租户 schema 中创建
        // 实际使用时，应该在租户创建时调用此方法
        // 这里仅作为示例，实际应该从 SchemaManagementService 调用
    }
    
    /**
     * 在指定 schema 中创建业务数据表
     */
    public void createBusinessTables(String schemaName) {
        try {
            jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            
            // 创建主表（包含审计字段和单据号）
            jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS business_objects (
                    id VARCHAR(64) PRIMARY KEY,
                    object_code VARCHAR(100) NOT NULL,
                    document_no VARCHAR(100),
                    data JSONB NOT NULL,
                    variables JSONB,
                    operator_id VARCHAR(64),
                    operator_dept_id VARCHAR(64),
                    operator_role_id VARCHAR(64),
                    created_by VARCHAR(64),
                    updated_by VARCHAR(64),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
            
            // 创建索引
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bo_object_code 
                ON business_objects(object_code)
            """);
            
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bo_created_at 
                ON business_objects(created_at)
            """);
            
            // 审计字段索引
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bo_operator_id 
                ON business_objects(operator_id)
            """);
            
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bo_created_by 
                ON business_objects(created_by)
            """);
            
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bo_updated_by 
                ON business_objects(updated_by)
            """);
            
            // 单据号唯一索引（在同一对象类型下唯一）
            try {
                jdbcTemplate.execute("""
                    CREATE UNIQUE INDEX idx_bo_document_no 
                    ON business_objects(object_code, document_no)
                    WHERE document_no IS NOT NULL
                """);
            } catch (Exception e) {
                // PostgreSQL不支持WHERE条件的唯一索引，改用普通唯一约束
                // 如果表已存在，需要先添加约束
                try {
                    jdbcTemplate.execute("""
                        ALTER TABLE business_objects 
                        ADD CONSTRAINT uk_bo_document_no 
                        UNIQUE (object_code, document_no)
                    """);
                } catch (Exception e2) {
                    // 约束可能已存在，忽略
                }
            }
            
            // 创建明细表
            jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS business_object_details (
                    id VARCHAR(64) PRIMARY KEY,
                    record_id VARCHAR(64) NOT NULL,
                    partition_id VARCHAR(64) NOT NULL,
                    row_index INTEGER NOT NULL,
                    data JSONB NOT NULL
                )
            """);
            
            // 创建明细表索引
            jdbcTemplate.execute("""
                CREATE INDEX IF NOT EXISTS idx_bod_record_id 
                ON business_object_details(record_id)
            """);
            
        } catch (Exception e) {
            throw new RuntimeException("创建业务数据表失败: " + e.getMessage(), e);
        }
    }
}

