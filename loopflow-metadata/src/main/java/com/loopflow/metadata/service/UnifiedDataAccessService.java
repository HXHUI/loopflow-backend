package com.loopflow.metadata.service;

import java.util.Map;
import java.util.List;

/**
 * 统一数据访问服务
 * 提供动态CRUD、复杂查询、事务管理功能
 */
public interface UnifiedDataAccessService {
    
    /**
     * 动态创建数据
     */
    Object createData(String objectName, Map<String, Object> data);
    
    /**
     * 动态查询数据
     */
    List<Map<String, Object>> queryData(String objectName, Map<String, Object> conditions);
    
    /**
     * 动态更新数据
     */
    Object updateData(String objectName, String id, Map<String, Object> data);
    
    /**
     * 动态删除数据
     */
    boolean deleteData(String objectName, String id);
    
    /**
     * 复杂查询
     */
    List<Map<String, Object>> complexQuery(String sql, Map<String, Object> parameters);
    
    /**
     * 批量操作
     */
    boolean batchOperation(String objectName, List<Map<String, Object>> operations);
    
    /**
     * 事务管理
     */
    <T> T executeInTransaction(java.util.function.Supplier<T> operation);
}
