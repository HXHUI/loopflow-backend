package com.loopflow.common.core;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.io.Serializable;

/**
 * 查询条件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryCondition implements Serializable {
    
    /**
     * 三参数构造函数
     */
    public QueryCondition(String field, String operator, Object value) {
        this.field = field;
        this.operator = operator;
        this.value = value;
        this.logicalOperator = "AND";
        this.subConditions = null;
    }
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 字段名
     */
    private String field;
    
    /**
     * 操作符
     */
    private String operator;
    
    /**
     * 字段值
     */
    private Object value;
    
    /**
     * 逻辑操作符（AND/OR）
     */
    private String logicalOperator = "AND";
    
    /**
     * 子条件
     */
    private QueryCondition[] subConditions;
    
    /**
     * 创建等于条件
     */
    public static QueryCondition eq(String field, Object value) {
        return new QueryCondition(field, "=", value);
    }
    
    /**
     * 创建不等于条件
     */
    public static QueryCondition ne(String field, Object value) {
        return new QueryCondition(field, "!=", value);
    }
    
    /**
     * 创建大于条件
     */
    public static QueryCondition gt(String field, Object value) {
        return new QueryCondition(field, ">", value);
    }
    
    /**
     * 创建大于等于条件
     */
    public static QueryCondition gte(String field, Object value) {
        return new QueryCondition(field, ">=", value);
    }
    
    /**
     * 创建小于条件
     */
    public static QueryCondition lt(String field, Object value) {
        return new QueryCondition(field, "<", value);
    }
    
    /**
     * 创建小于等于条件
     */
    public static QueryCondition lte(String field, Object value) {
        return new QueryCondition(field, "<=", value);
    }
    
    /**
     * 创建模糊查询条件
     */
    public static QueryCondition like(String field, Object value) {
        return new QueryCondition(field, "LIKE", value);
    }
    
    /**
     * 创建IN条件
     */
    public static QueryCondition in(String field, Object value) {
        return new QueryCondition(field, "IN", value);
    }
    
    /**
     * 创建NOT IN条件
     */
    public static QueryCondition notIn(String field, Object value) {
        return new QueryCondition(field, "NOT IN", value);
    }
    
    /**
     * 创建IS NULL条件
     */
    public static QueryCondition isNull(String field) {
        return new QueryCondition(field, "IS NULL", null);
    }
    
    /**
     * 创建IS NOT NULL条件
     */
    public static QueryCondition isNotNull(String field) {
        return new QueryCondition(field, "IS NOT NULL", null);
    }
}
