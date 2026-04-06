package com.loopflow.businessdata.config;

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
 * 数据源配置
 * 
 * 明确配置两个数据源：
 * - PostgreSQL 数据源（Primary）：用于业务数据，MyBatis Plus 使用
 * - MySQL 数据源：用于查询用户token信息
 */
@Configuration
@MapperScan(basePackages = "com.loopflow.businessdata.mapper", sqlSessionFactoryRef = "postgresSqlSessionFactory")
public class DataSourceConfig {
    
    /**
     * 租户业务数据库数据源 (PostgreSQL) - Primary
     * 这是 MyBatis Plus 使用的主要数据源
     */
    @Bean(name = "dataSource")
    @Primary
    public DataSource dataSource() {
        DataSource dataSource = DataSourceBuilder.create()
                .driverClassName("org.postgresql.Driver")
                .url("jdbc:postgresql://localhost:5432/tenant_business")
                .username("loopflow")
                .password("loopflow123")
                .build();
        
        System.out.println("=== DataSourceConfig: 创建 PostgreSQL 数据源 (Primary) ===");
        System.out.println("URL: jdbc:postgresql://localhost:5432/tenant_business");
        return dataSource;
    }
    
    /**
     * PostgreSQL SqlSessionFactory - MyBatis Plus主SqlSessionFactory
     */
    @Bean(name = "postgresSqlSessionFactory")
    @Primary
    public SqlSessionFactory postgresSqlSessionFactory(@Qualifier("dataSource") DataSource dataSource) throws Exception {
        MybatisSqlSessionFactoryBean sessionFactory = new MybatisSqlSessionFactoryBean();
        sessionFactory.setDataSource(dataSource);
        
        // 配置MyBatis Plus全局配置
        GlobalConfig globalConfig = new GlobalConfig();
        GlobalConfig.DbConfig dbConfig = new GlobalConfig.DbConfig();
        dbConfig.setIdType(com.baomidou.mybatisplus.annotation.IdType.ASSIGN_UUID);
        dbConfig.setLogicDeleteField("deleted");
        dbConfig.setLogicDeleteValue("1");
        dbConfig.setLogicNotDeleteValue("0");
        globalConfig.setDbConfig(dbConfig);
        sessionFactory.setGlobalConfig(globalConfig);
        
        // 配置MyBatis
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.setMapUnderscoreToCamelCase(true);
        sessionFactory.setConfiguration(configuration);
        
        return sessionFactory.getObject();
    }
    
    /**
     * 租户业务数据库JdbcTemplate (PostgreSQL) - Primary
     */
    @Bean(name = "jdbcTemplate")
    @Primary
    public JdbcTemplate jdbcTemplate(@Qualifier("dataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
    
    /**
     * PostgreSQL 事务管理器 - MyBatis Plus主事务管理器
     */
    @Bean(name = "transactionManager")
    @Primary
    public PlatformTransactionManager transactionManager(@Qualifier("dataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
    
    /**
     * 平台元数据库数据源 (MySQL) - 用于查询用户token信息
     */
    @Bean(name = "platformDataSource")
    public DataSource platformDataSource() {
        // 尝试从环境变量或配置文件读取，如果没有则使用默认值
        // 与 loopflow-tenant 保持一致，不指定 connectionCollation，使用数据库默认排序规则
        String url = System.getProperty("platform.datasource.url", 
            "jdbc:mysql://localhost:3306/platform_metadata?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai");
        String username = System.getProperty("platform.datasource.username", "root");
        String password = System.getProperty("platform.datasource.password", "root");
        
        DataSource dataSource = DataSourceBuilder.create()
                .url(url)
                .username(username)
                .password(password)
                .driverClassName("com.mysql.cj.jdbc.Driver")
                .build();
        
        System.out.println("=== DataSourceConfig: 创建 MySQL 数据源 (platformDataSource) ===");
        System.out.println("URL: " + url);
        return dataSource;
    }
    
    /**
     * 平台元数据库JdbcTemplate (MySQL)
     */
    @Bean(name = "platformJdbcTemplate")
    public JdbcTemplate platformJdbcTemplate(@Qualifier("platformDataSource") DataSource dataSource) {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        System.out.println("=== DataSourceConfig: 创建 platformJdbcTemplate ===");
        return jdbcTemplate;
    }
}

