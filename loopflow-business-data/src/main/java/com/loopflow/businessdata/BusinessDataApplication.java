package com.loopflow.businessdata;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 业务数据管理服务
 * 
 * 数据源配置：
 * - 使用 DataSourceConfig 中手动配置的数据源
 * - PostgreSQL 数据源（Primary）用于 MyBatis Plus
 * - MySQL 数据源用于查询 token
 */
@SpringBootApplication
public class BusinessDataApplication {
    public static void main(String[] args) {
        SpringApplication.run(BusinessDataApplication.class, args);
    }
}
