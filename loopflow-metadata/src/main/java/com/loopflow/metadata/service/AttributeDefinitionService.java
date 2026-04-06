package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.context.TenantContextHolder;
import com.loopflow.metadata.entity.AttributeDefinition;
import com.loopflow.metadata.mapper.AttributeDefinitionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 字段定义管理服务
 */
@Service
public class AttributeDefinitionService {
    
    @Autowired
    private AttributeDefinitionMapper attributeDefinitionMapper;
    
    @Autowired(required = false)
    private JdbcTemplate jdbcTemplate;
    
    /**
     * 设置当前连接的 search_path
     */
    private void setSearchPath() {
        String schemaName = TenantContextHolder.getCurrentSchemaName();
        if (schemaName != null && jdbcTemplate != null) {
            try {
                jdbcTemplate.execute("SET search_path TO \"" + schemaName + "\", public");
            } catch (Exception e) {
                // 忽略错误，可能已经设置过
            }
        }
    }
    
    /**
     * 创建字段定义
     */
    public AttributeDefinition createAttributeDefinition(AttributeDefinition attributeDefinition) {
        setSearchPath();
        // 生成ID（如果没有提供）
        if (attributeDefinition.getId() == null) {
            attributeDefinition.setId(java.util.UUID.randomUUID().toString().replace("-", ""));
        }
        attributeDefinition.setCreatedAt(LocalDateTime.now());
        attributeDefinition.setUpdatedAt(LocalDateTime.now());
        
        // 如果没有设置显示顺序，默认为0
        if (attributeDefinition.getDisplayOrder() == null) {
            attributeDefinition.setDisplayOrder(0);
        }
        
        // 如果没有设置是否必填，默认为false
        if (attributeDefinition.getIsRequired() == null) {
            attributeDefinition.setIsRequired(false);
        }
        
        // 如果没有设置是否唯一，默认为false
        if (attributeDefinition.getIsUnique() == null) {
            attributeDefinition.setIsUnique(false);
        }
        
        attributeDefinitionMapper.insert(attributeDefinition);
        return attributeDefinition;
    }
    
    /**
     * 根据ID获取字段定义
     */
    public AttributeDefinition getAttributeDefinition(String id) {
        setSearchPath();
        return attributeDefinitionMapper.selectById(id);
    }
    
    /**
     * 根据对象ID获取字段列表
     */
    public List<AttributeDefinition> getAttributesByObjectId(String objectId) {
        setSearchPath();
        QueryWrapper<AttributeDefinition> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_id", objectId);
        queryWrapper.orderByAsc("display_order", "created_at");
        return attributeDefinitionMapper.selectList(queryWrapper);
    }
    
    /**
     * 根据对象编码获取字段列表
     */
    public List<AttributeDefinition> getAttributesByObjectCode(String objectCode) {
        setSearchPath();
        // 通过对象编码查询对象ID，然后查询字段定义
        // 简化实现，直接通过SQL查询
        return attributeDefinitionMapper.selectList(
            new QueryWrapper<AttributeDefinition>()
                .inSql("object_id", 
                    "SELECT id FROM object_definitions WHERE code = '" + objectCode + "'")
                .orderByAsc("display_order", "created_at")
        );
    }
    
    /**
     * 更新字段定义
     */
    public AttributeDefinition updateAttributeDefinition(AttributeDefinition attributeDefinition) {
        setSearchPath();
        attributeDefinition.setUpdatedAt(LocalDateTime.now());
        attributeDefinitionMapper.updateById(attributeDefinition);
        return attributeDefinition;
    }
    
    /**
     * 删除字段定义
     */
    public boolean deleteAttributeDefinition(String id) {
        setSearchPath();
        return attributeDefinitionMapper.deleteById(id) > 0;
    }
    
    /**
     * 批量创建字段定义
     */
    public List<AttributeDefinition> batchCreateAttributeDefinitions(List<AttributeDefinition> attributeDefinitions) {
        for (AttributeDefinition attributeDefinition : attributeDefinitions) {
            createAttributeDefinition(attributeDefinition);
        }
        return attributeDefinitions;
    }
}
