package com.loopflow.tenant.config;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;

import javax.sql.DataSource;

/**
 * 多数据源配置
 * 默认数据源：MySQL (MyBatis Plus使用)
 * 租户业务数据库：PostgreSQL (手动配置)
 */
@Configuration
@MapperScan(basePackages = "com.loopflow.tenant.mapper", sqlSessionFactoryRef = "platformSqlSessionFactory")
public class DataSourceConfig {

    /**
     * 平台元数据库数据源 (MySQL) - MyBatis Plus主数据源
     */
    @Bean(name = "platformDataSource")
    @Primary
    public DataSource platformDataSource() {
        return DataSourceBuilder.create()
                .url("jdbc:mysql://localhost:3306/platform_metadata?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai")
                .username("root")
                .password("root")
                .driverClassName("com.mysql.cj.jdbc.Driver")
                .build();
    }

    /**
     * 租户业务数据库数据源 (PostgreSQL)
     */
    @Bean(name = "tenantDataSource")
    public DataSource tenantDataSource() {
        return DataSourceBuilder.create()
                .url("jdbc:postgresql://localhost:5432/tenant_business")
                .username("loopflow")
                .password("loopflow123")
                .driverClassName("org.postgresql.Driver")
                .build();
    }

    /**
     * 平台元数据库SqlSessionFactory (MySQL) - MyBatis Plus主SqlSessionFactory
     */
    @Bean(name = "platformSqlSessionFactory")
    @Primary
    public SqlSessionFactory platformSqlSessionFactory(@Qualifier("platformDataSource") DataSource dataSource) throws Exception {
        MybatisSqlSessionFactoryBean sessionFactory = new MybatisSqlSessionFactoryBean();
        sessionFactory.setDataSource(dataSource);
        
        // 配置MyBatis Plus全局配置
        GlobalConfig globalConfig = new GlobalConfig();
        GlobalConfig.DbConfig dbConfig = new GlobalConfig.DbConfig();
        dbConfig.setIdType(com.baomidou.mybatisplus.annotation.IdType.ASSIGN_ID);
        dbConfig.setLogicDeleteField("deleted");
        dbConfig.setLogicDeleteValue("1");
        dbConfig.setLogicNotDeleteValue("0");
        globalConfig.setDbConfig(dbConfig);
        sessionFactory.setGlobalConfig(globalConfig);
        
        // 配置MyBatis
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.setLogImpl(org.apache.ibatis.logging.stdout.StdOutImpl.class);
        sessionFactory.setConfiguration(configuration);
        
        return sessionFactory.getObject();
    }

    /**
     * 平台元数据库JdbcTemplate (MySQL)
     */
    @Bean(name = "platformJdbcTemplate")
    @Primary
    public JdbcTemplate platformJdbcTemplate(@Qualifier("platformDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * 租户业务数据库JdbcTemplate (PostgreSQL)
     */
    @Bean(name = "tenantJdbcTemplate")
    public JdbcTemplate tenantJdbcTemplate(@Qualifier("tenantDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * 平台元数据库事务管理器 (MySQL) - MyBatis Plus主事务管理器
     */
    @Bean(name = "platformTransactionManager")
    @Primary
    public PlatformTransactionManager platformTransactionManager(@Qualifier("platformDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    /**
     * 租户业务数据库事务管理器 (PostgreSQL)
     */
    @Bean(name = "tenantTransactionManager")
    public PlatformTransactionManager tenantTransactionManager(@Qualifier("tenantDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
