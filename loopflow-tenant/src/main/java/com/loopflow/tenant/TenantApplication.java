package com.loopflow.tenant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;

/**
 * 租户管理服务启动类 - 数据库版本
 * 平台基础域 - 租户管理域
 * 使用MyBatis Plus，禁用JPA/Hibernate
 */
@SpringBootApplication(
    scanBasePackages = {"com.loopflow.tenant"},
    exclude = {
        HibernateJpaAutoConfiguration.class,
        DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class
    }
)
public class TenantApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(TenantApplication.class, args);
    }
}