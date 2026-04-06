package com.loopflow.tenant.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 租户代码生成服务
 * 自动生成唯一的租户代码，避免重复和错误
 */
@Service
public class TenantCodeGeneratorService {

    @Autowired
    @Qualifier("platformJdbcTemplate")
    private JdbcTemplate platformJdbcTemplate;

    /**
     * 生成租户代码
     * 格式：TENANT_YYYYMMDD_XXXX
     * 其中：
     * - TENANT: 固定前缀
     * - YYYYMMDD: 当前日期
     * - XXXX: 4位随机数字
     * 
     * @return 唯一的租户代码
     */
    public String generateTenantCode() {
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "TENANT_" + dateStr + "_";
        
        // 生成4位随机数字
        int randomNum = ThreadLocalRandom.current().nextInt(1000, 10000);
        String candidateCode = prefix + randomNum;
        
        // 检查是否已存在，如果存在则重新生成
        int maxAttempts = 100; // 最多尝试100次
        int attempts = 0;
        
        while (isTenantCodeExists(candidateCode) && attempts < maxAttempts) {
            randomNum = ThreadLocalRandom.current().nextInt(1000, 10000);
            candidateCode = prefix + randomNum;
            attempts++;
        }
        
        if (attempts >= maxAttempts) {
            // 如果随机生成失败，使用时间戳
            candidateCode = prefix + System.currentTimeMillis() % 10000;
        }
        
        return candidateCode;
    }

    /**
     * 检查租户代码是否已存在
     * 
     * @param tenantCode 租户代码
     * @return true如果存在，false如果不存在
     */
    private boolean isTenantCodeExists(String tenantCode) {
        try {
            String sql = "SELECT COUNT(*) FROM tenants WHERE tenant_code = ? AND deleted = 0";
            Integer count = platformJdbcTemplate.queryForObject(sql, Integer.class, tenantCode);
            return count != null && count > 0;
        } catch (Exception e) {
            // 如果查询失败，假设不存在，继续生成
            return false;
        }
    }

    /**
     * 生成自定义格式的租户代码
     * 
     * @param prefix 自定义前缀
     * @return 唯一的租户代码
     */
    public String generateCustomTenantCode(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) {
            return generateTenantCode();
        }
        
        // 清理前缀，只保留字母、数字和下划线
        String cleanPrefix = prefix.trim().replaceAll("[^a-zA-Z0-9_]", "").toUpperCase();
        if (cleanPrefix.isEmpty()) {
            return generateTenantCode();
        }
        
        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String baseCode = cleanPrefix + "_" + dateStr + "_";
        
        // 生成4位随机数字
        int randomNum = ThreadLocalRandom.current().nextInt(1000, 10000);
        String candidateCode = baseCode + randomNum;
        
        // 检查是否已存在，如果存在则重新生成
        int maxAttempts = 100;
        int attempts = 0;
        
        while (isTenantCodeExists(candidateCode) && attempts < maxAttempts) {
            randomNum = ThreadLocalRandom.current().nextInt(1000, 10000);
            candidateCode = baseCode + randomNum;
            attempts++;
        }
        
        if (attempts >= maxAttempts) {
            // 如果随机生成失败，使用时间戳
            candidateCode = baseCode + System.currentTimeMillis() % 10000;
        }
        
        return candidateCode;
    }

    /**
     * 验证租户代码格式
     * 
     * @param tenantCode 租户代码
     * @return true如果格式正确，false如果格式错误
     */
    public boolean validateTenantCodeFormat(String tenantCode) {
        if (tenantCode == null || tenantCode.trim().isEmpty()) {
            return false;
        }
        
        // 租户代码格式：字母数字下划线，长度3-50
        String pattern = "^[a-zA-Z0-9_]{3,50}$";
        return tenantCode.matches(pattern);
    }

    /**
     * 检查租户代码是否可用（不存在且格式正确）
     * 
     * @param tenantCode 租户代码
     * @return true如果可用，false如果不可用
     */
    public boolean isTenantCodeAvailable(String tenantCode) {
        return validateTenantCodeFormat(tenantCode) && !isTenantCodeExists(tenantCode);
    }
}
