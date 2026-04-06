package com.loopflow.common.core;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 分页查询参数
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageQuery implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 当前页码
     */
    private Integer current = 1;
    
    /**
     * 每页大小
     */
    private Integer size = 10;
    
    /**
     * 排序字段
     */
    private String orderBy;
    
    /**
     * 排序方向
     */
    private String orderDirection = "ASC";
    
    /**
     * 查询条件
     */
    private List<QueryCondition> conditions;
    
    /**
     * 租户ID
     */
    private String tenantId;
}
