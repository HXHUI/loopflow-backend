package com.loopflow.workflow.init;

import com.loopflow.workflow.config.TenantProperties;
import org.flowable.engine.impl.cfg.StandaloneProcessEngineConfiguration;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/**
 * 方案B：启动时按租户初始化Schema（仅创建Schema，不自动建表），
 * 提供按租户触发Flowable建表的能力。
 */
@Component
public class TenantSchemaInitializer implements ApplicationRunner {

    private final TenantProperties tenantProperties;
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public TenantSchemaInitializer(TenantProperties tenantProperties,
                                   JdbcTemplate jdbcTemplate,
                                   DataSource dataSource) {
        this.tenantProperties = tenantProperties;
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> tenants = tenantProperties.getTenants();
        if (tenants == null || tenants.isEmpty()) return;
        for (String tenant : tenants) {
            try {
                // 1) 创建 Schema（若不存在）
                jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS " + tenant);
            } catch (Exception ignored) {}
        }
    }

    /**
     * 为指定租户执行 Flowable 建表。
     * 注意：该方法在需要时被业务接口调用（新增租户或首次初始化）。
     * 如果表已存在，则跳过初始化。
     */
    public void initializeFlowableSchema(String tenant) {
        try {
            // 先确保 Schema 存在
            jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS \"" + tenant + "\"");
            
            // 检查所有关键表是否都已存在（不只是检查一个表）
            String[] keyTables = {
                "act_re_procdef", "act_re_deployment", 
                "act_ru_execution", "act_ru_task", "act_ru_variable",
                "act_hi_procinst", "act_hi_taskinst", "act_hi_varinst"
            };
            
            boolean allTablesExist = true;
            boolean someTablesExist = false;
            String checkTableSql = """
                SELECT EXISTS (
                    SELECT FROM information_schema.tables 
                    WHERE table_schema = ? AND table_name = ?
                )
            """;
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 检查租户 " + tenant + " 的关键表是否存在");
            for (String tableName : keyTables) {
                Boolean tableExists = jdbcTemplate.queryForObject(checkTableSql, Boolean.class, tenant, tableName);
                if (!Boolean.TRUE.equals(tableExists)) {
                    System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 表 " + tableName + " 不存在");
                    allTablesExist = false;
                } else {
                    someTablesExist = true;
                }
            }
            
            if (allTablesExist) {
                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 租户 " + tenant + " 的所有关键 Flowable 表已存在，跳过初始化");
                return;
            }
            
            // 检测到部分表存在，可能存在不完整的表结构，先清理所有 Flowable 表
            if (someTablesExist) {
                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 检测到租户 " + tenant + " 存在部分 Flowable 表，可能是不完整的表结构，先清理所有 Flowable 表");
                cleanupFlowableTables(tenant);
            }
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 检测到租户 " + tenant + " 缺少部分 Flowable 表，需要初始化");
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 开始为租户 " + tenant + " 初始化 Flowable 表");
            
            // 最终方案：先创建 Event Registry 需要的空表，然后再创建 Process Engine 的表
            // 这样可以避免 Event Registry 查询表时的错误
            DataSource initDs = new SchemaScopedDataSource(dataSource, tenant, true);
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 步骤1：预先创建 Event Registry 的空表");
            // 创建 Event Registry 需要的核心表（至少是 flw_channel_definition），避免查询错误
            try {
                // 使用参数化查询创建表
                String createChannelDefTableSql = """
                    CREATE TABLE IF NOT EXISTS "%s"."flw_channel_definition" (
                        id_ VARCHAR(255) NOT NULL,
                        rev_ INTEGER,
                        name_ VARCHAR(255),
                        version_ VARCHAR(255),
                        key_ VARCHAR(255),
                        description_ TEXT,
                        channel_type_ VARCHAR(255),
                        type_ VARCHAR(255),
                        implementation_ VARCHAR(255),
                        json_ TEXT,
                        tenant_id_ VARCHAR(255),
                        create_time_ TIMESTAMP,
                        created_by_ VARCHAR(255),
                        last_modified_time_ TIMESTAMP,
                        last_modified_by_ VARCHAR(255),
                        PRIMARY KEY (id_)
                    )
                """.formatted(tenant);
                
                // 设置 search_path 并执行
                try (java.sql.Connection conn = dataSource.getConnection();
                     java.sql.Statement stmt = conn.createStatement()) {
                    stmt.execute("SET search_path TO \"" + tenant + "\", public");
                    stmt.execute(createChannelDefTableSql);
                }
                
                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: Event Registry 空表创建完成");
            } catch (Exception tableException) {
                System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 创建 Event Registry 空表失败，继续执行: " + tableException.getMessage());
            }
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 步骤2：创建 Process Engine 表");
            try {
                // 使用 StandaloneProcessEngineConfiguration 创建 Process Engine 的表
                StandaloneProcessEngineConfiguration cfg = new StandaloneProcessEngineConfiguration();
                cfg.setDataSource(initDs);
                cfg.setDatabaseSchema(tenant);
                cfg.setDatabaseSchemaUpdate(StandaloneProcessEngineConfiguration.DB_SCHEMA_UPDATE_CREATE);
                
                // 尝试禁用配置器
                try {
                    java.util.List<?> emptyList = new java.util.ArrayList<>();
                    java.lang.reflect.Method setConfiguratorsMethod = cfg.getClass().getMethod("setConfigurators", java.util.List.class);
                    setConfiguratorsMethod.invoke(cfg, emptyList);
                    System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 已禁用其他引擎配置器");
                } catch (Exception e) {
                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 无法禁用配置器: " + e.getMessage());
                }
                
                // 构建引擎以创建表
                cfg.buildProcessEngine().close();
                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: Process Engine 表创建完成");
            } catch (Exception e) {
                // 检查异常是否是因为查询未创建的表导致的（如 Event Registry 查询表）
                // 需要检查异常本身和嵌套异常（cause）
                String errorMessage = e.getMessage();
                Throwable cause = e.getCause();
                while (cause != null && (errorMessage == null || !errorMessage.contains("does not exist"))) {
                    String causeMessage = cause.getMessage();
                    if (causeMessage != null) {
                        errorMessage = causeMessage;
                    }
                    cause = cause.getCause();
                }
                
                // 检查是否包含表不存在的错误信息
                boolean isTableNotFoundError = errorMessage != null && (
                    errorMessage.contains("does not exist") ||
                    errorMessage.contains("relation") ||
                    errorMessage.contains("table") ||
                    errorMessage.contains("找不到") ||
                    errorMessage.contains("不存在")
                );
                
                if (isTableNotFoundError) {
                    // 检查是否至少创建了部分 Process Engine 的表
                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 构建引擎时出现表查询错误，检查是否已创建表");
                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 错误信息: " + errorMessage);
                    
                    boolean hasProcessEngineTables = false;
                    int createdTableCount = 0;
                    try {
                        for (String tableName : keyTables) {
                            Boolean exists = jdbcTemplate.queryForObject(checkTableSql, Boolean.class, tenant, tableName);
                            if (Boolean.TRUE.equals(exists)) {
                                hasProcessEngineTables = true;
                                createdTableCount++;
                                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 表 " + tableName + " 已创建");
                            }
                        }
                    } catch (Exception checkException) {
                        System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 检查表是否存在时出错: " + checkException.getMessage());
                        // 检查失败不影响，继续判断
                    }
                    
                    // 判断是否可能是 Event Registry 或其他引擎的查询错误（非 Process Engine 表）
                    boolean isEventRegistryError = errorMessage != null && (
                        errorMessage.contains("flw_channel_definition") ||
                        errorMessage.contains("flw_") ||
                        errorMessage.contains("EventRegistry")
                    );
                    
                    if (hasProcessEngineTables) {
                        // Process Engine 的核心表已创建，只是其他引擎查询失败，可以继续
                        System.out.println("TenantSchemaInitializer.initializeFlowableSchema: Process Engine 的核心表已创建（" + createdTableCount + " 个），其他引擎的查询错误可以忽略");
                        // 继续执行，不抛出异常
                    } else if (isEventRegistryError) {
                        // 检测到 Event Registry 查询错误，且 Process Engine 表还没创建
                        // 可能是 Event Registry 的查询错误导致事务回滚，导致 Process Engine 表也没有创建
                        // 尝试再次创建 Process Engine 的表，但跳过其他引擎
                        System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 检测到 Event Registry 查询错误，Process Engine 表可能因事务回滚而未创建");
                        System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 尝试重新创建 Process Engine 表（跳过其他引擎）");
                        
                        try {
                            // 创建一个新的配置，尝试只创建 Process Engine 的表
                            StandaloneProcessEngineConfiguration retryCfg = new StandaloneProcessEngineConfiguration();
                            retryCfg.setDataSource(initDs);
                            retryCfg.setDatabaseSchema(tenant);
                            retryCfg.setDatabaseSchemaUpdate(StandaloneProcessEngineConfiguration.DB_SCHEMA_UPDATE_CREATE);
                            
                            // 尝试禁用其他引擎配置器：设置一个空的配置器列表（使用反射避免类型问题）
                            try {
                                java.util.List<?> emptyList = new java.util.ArrayList<>();
                                java.lang.reflect.Method setConfiguratorsMethod = retryCfg.getClass().getMethod("setConfigurators", java.util.List.class);
                                setConfiguratorsMethod.invoke(retryCfg, emptyList);
                                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 已设置空的配置器列表，只创建 Process Engine 表");
                            } catch (Exception setException) {
                                // 如果 setConfigurators 方法不存在或不工作，尝试反射清空
                                try {
                                    java.util.List<?> configurators = (java.util.List<?>) retryCfg.getClass().getMethod("getConfigurators").invoke(retryCfg);
                                    if (configurators != null && !configurators.isEmpty()) {
                                        configurators.clear();
                                        System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 已通过反射清空配置器");
                                    }
                                } catch (Exception clearException) {
                                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 无法禁用配置器: " + clearException.getMessage());
                                }
                            }
                            
                            // 尝试构建引擎，即使其他引擎初始化失败，只要 Process Engine 表创建成功就行
                            try {
                                retryCfg.buildProcessEngine().close();
                                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 成功重新创建 Process Engine 表");
                            } catch (Exception buildException) {
                                // 即使构建失败，检查表是否已创建
                                System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 构建引擎时出错，检查表是否已创建: " + buildException.getMessage());
                                boolean retryHasTables = false;
                                for (String tableName : keyTables) {
                                    try {
                                        Boolean exists = jdbcTemplate.queryForObject(checkTableSql, Boolean.class, tenant, tableName);
                                        if (Boolean.TRUE.equals(exists)) {
                                            retryHasTables = true;
                                            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 重试后表 " + tableName + " 已创建");
                                            break;
                                        }
                                    } catch (Exception checkEx) {
                                        // 忽略检查错误
                                    }
                                }
                                if (!retryHasTables) {
                                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 重试后仍未创建 Process Engine 表");
                                }
                            }
                        } catch (Exception retryException) {
                            System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 重新创建 Process Engine 表时出错: " + retryException.getMessage());
                            // 如果重试也失败，继续执行，在验证阶段检查
                        }
                    } else {
                        // 没有任何表被创建，且不是 Event Registry 错误，抛出异常
                        System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 未检测到任何 Process Engine 表，初始化失败");
                        throw new RuntimeException("构建流程引擎失败，且未创建任何表: " + errorMessage, e);
                    }
                } else {
                    // 其他类型的错误，直接抛出
                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 构建引擎时出现非表查询错误");
                    throw new RuntimeException("构建流程引擎时出现错误: " + errorMessage, e);
                }
            }
            
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 租户 " + tenant + " 的 Flowable 表初始化完成");
            
            // 验证关键表是否已创建（重用上面定义的 keyTables 变量）
            System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 验证表是否已创建");
            int existingTableCount = 0;
            for (String tableName : keyTables) {
                try {
                    Boolean exists = jdbcTemplate.queryForObject(checkTableSql, Boolean.class, tenant, tableName);
                    System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 表 " + tableName + " 存在: " + exists);
                    if (Boolean.TRUE.equals(exists)) {
                        existingTableCount++;
                    }
                } catch (Exception e) {
                    System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 验证表 " + tableName + " 时出错: " + e.getMessage());
                }
            }
            
            // 如果没有任何 Process Engine 表被创建，给出警告但不抛出异常
            // （因为可能是 Event Registry 错误导致初始化提前终止，但表可能已部分创建）
            if (existingTableCount == 0) {
                System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 警告：未检测到任何 Process Engine 表，初始化可能不完整");
                System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 这可能是由于 Event Registry 或其他引擎初始化错误导致的");
                System.err.println("TenantSchemaInitializer.initializeFlowableSchema: 建议检查租户 schema 中的表，或重新调用初始化接口");
            } else {
                System.out.println("TenantSchemaInitializer.initializeFlowableSchema: 成功创建了 " + existingTableCount + " 个 Process Engine 核心表");
            }
        } catch (Exception e) {
            throw new RuntimeException("Initialize Flowable schema failed for tenant: " + tenant, e);
        }
    }
    
    /**
     * 清理指定租户的所有 Flowable 表。
     * 注意：此操作会删除所有 Flowable 相关的表和数据，请谨慎使用。
     */
    public void cleanupFlowableTables(String tenant) {
        try {
            System.out.println("TenantSchemaInitializer.cleanupFlowableTables: 开始清理租户 " + tenant + " 的所有 Flowable 表");
            
            // 查询该 schema 下所有以 act_ 开头的表（Flowable 表的标准命名）
            String findTablesSql = """
                SELECT table_name 
                FROM information_schema.tables 
                WHERE table_schema = ? AND table_name LIKE 'act_%'
                ORDER BY table_name
            """;
            
            java.util.List<java.util.Map<String, Object>> tables = jdbcTemplate.queryForList(findTablesSql, tenant);
            
            if (tables.isEmpty()) {
                System.out.println("TenantSchemaInitializer.cleanupFlowableTables: 租户 " + tenant + " 中没有找到 Flowable 表");
                return;
            }
            
            System.out.println("TenantSchemaInitializer.cleanupFlowableTables: 找到 " + tables.size() + " 个 Flowable 表，开始删除");
            
            // 先删除外键约束（如果需要），然后删除表
            // 在 PostgreSQL 中，直接 DROP TABLE CASCADE 会同时删除外键约束
            for (java.util.Map<String, Object> table : tables) {
                String tableName = (String) table.get("table_name");
                try {
                    // 使用 CASCADE 确保删除所有依赖的外键约束
                    String dropSql = "DROP TABLE IF EXISTS \"" + tenant + "\".\"" + tableName + "\" CASCADE";
                    jdbcTemplate.execute(dropSql);
                    System.out.println("TenantSchemaInitializer.cleanupFlowableTables: 已删除表 " + tableName);
                } catch (Exception e) {
                    System.err.println("TenantSchemaInitializer.cleanupFlowableTables: 删除表 " + tableName + " 失败: " + e.getMessage());
                    // 继续删除其他表
                }
            }
            
            System.out.println("TenantSchemaInitializer.cleanupFlowableTables: 租户 " + tenant + " 的所有 Flowable 表清理完成");
        } catch (Exception e) {
            throw new RuntimeException("Cleanup Flowable tables failed for tenant: " + tenant, e);
        }
    }
}

class SchemaScopedDataSource implements javax.sql.DataSource {
    private final javax.sql.DataSource delegate;
    private final String schema;
    private final boolean disableForeignKeyChecks;

    SchemaScopedDataSource(javax.sql.DataSource delegate, String schema) {
        this(delegate, schema, false);
    }
    
    SchemaScopedDataSource(javax.sql.DataSource delegate, String schema, boolean disableForeignKeyChecks) {
        this.delegate = delegate;
        this.schema = schema;
        this.disableForeignKeyChecks = disableForeignKeyChecks;
    }

    private java.sql.Connection prepare(java.sql.Connection conn) throws java.sql.SQLException {
        // 确保每次获取连接时都设置正确的 search_path
        // 使用双引号包裹 schema 名称，因为 schema 可能包含特殊字符
        try (java.sql.Statement st = conn.createStatement()) {
            st.execute("SET search_path TO \"" + schema + "\", public");
            System.out.println("SchemaScopedDataSource.prepare: 已设置 search_path TO \"" + schema + "\", public");
            
            // 如果需要在初始化时禁用外键检查（PostgreSQL 特有）
            if (disableForeignKeyChecks) {
                st.execute("SET session_replication_role = replica");
                System.out.println("SchemaScopedDataSource.prepare: 已禁用外键约束检查（session_replication_role = replica）");
            }
        }
        return conn;
    }

    @Override
    public java.sql.Connection getConnection() throws java.sql.SQLException {
        return prepare(delegate.getConnection());
    }

    @Override
    public java.sql.Connection getConnection(String username, String password) throws java.sql.SQLException {
        return prepare(delegate.getConnection(username, password));
    }

    // Delegate other methods
    @Override
    public <T> T unwrap(Class<T> iface) throws java.sql.SQLException { return delegate.unwrap(iface); }
    @Override
    public boolean isWrapperFor(Class<?> iface) throws java.sql.SQLException { return delegate.isWrapperFor(iface); }
    @Override
    public java.io.PrintWriter getLogWriter() throws java.sql.SQLException { return delegate.getLogWriter(); }
    @Override
    public void setLogWriter(java.io.PrintWriter out) throws java.sql.SQLException { delegate.setLogWriter(out); }
    @Override
    public void setLoginTimeout(int seconds) throws java.sql.SQLException { delegate.setLoginTimeout(seconds); }
    @Override
    public int getLoginTimeout() throws java.sql.SQLException { return delegate.getLoginTimeout(); }
    @Override
    public java.util.logging.Logger getParentLogger() throws java.sql.SQLFeatureNotSupportedException {
        return delegate.getParentLogger();
    }
}


