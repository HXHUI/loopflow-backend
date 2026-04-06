package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 行业模板实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("industry_template")
public class IndustryTemplate {
    
    @TableId(value = "id", type = IdType.INPUT)
    private String id;
    
    /**
     * 模板名称
     */
    private String templateName;
    
    /**
     * 模板代码
     */
    private String templateCode;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 版本
     */
    private String version;
    
    /**
     * 模板配置（JSON格式）
     */
    private String templateConfig;
    
    /**
     * 状态
     */
    private String status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}
