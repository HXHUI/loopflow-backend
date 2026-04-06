package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.context.TenantContextHolder;
import com.loopflow.metadata.entity.ObjectFieldRelation;
import com.loopflow.metadata.mapper.ObjectFieldRelationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * 对象-字段关系管理服务
 */
@Service
public class ObjectFieldRelationService {
    
    @Autowired
    private ObjectFieldRelationMapper objectFieldRelationMapper;
    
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
     * 创建对象-字段关系
     */
    public ObjectFieldRelation createRelation(ObjectFieldRelation relation) {
        setSearchPath();
        if (relation.getId() == null) {
            relation.setId(UUID.randomUUID().toString().replace("-", ""));
        }
        if (relation.getIsRequired() == null) {
            relation.setIsRequired(false);
        }
        if (relation.getDisplayOrder() == null) {
            relation.setDisplayOrder(0);
        }
        objectFieldRelationMapper.insert(relation);
        return relation;
    }
    
    /**
     * 根据对象ID获取关联的字段关系列表
     */
    public List<ObjectFieldRelation> getRelationsByObjectId(String objectId) {
        setSearchPath();
        QueryWrapper<ObjectFieldRelation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_id", objectId);
        queryWrapper.orderByAsc("display_order");
        return objectFieldRelationMapper.selectList(queryWrapper);
    }
    
    /**
     * 根据ID获取关系
     */
    public ObjectFieldRelation getRelationById(String id) {
        setSearchPath();
        return objectFieldRelationMapper.selectById(id);
    }
    
    /**
     * 更新关系
     */
    public ObjectFieldRelation updateRelation(ObjectFieldRelation relation) {
        setSearchPath();
        objectFieldRelationMapper.updateById(relation);
        return relation;
    }
    
    /**
     * 删除关系
     */
    public boolean deleteRelation(String id) {
        setSearchPath();
        return objectFieldRelationMapper.deleteById(id) > 0;
    }
    
    /**
     * 删除对象的所有字段关系
     */
    public boolean deleteRelationsByObjectId(String objectId) {
        setSearchPath();
        QueryWrapper<ObjectFieldRelation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_id", objectId);
        return objectFieldRelationMapper.delete(queryWrapper) > 0;
    }
    
    /**
     * 检查关系是否存在
     */
    public boolean relationExists(String objectId, String fieldId) {
        setSearchPath();
        QueryWrapper<ObjectFieldRelation> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_id", objectId);
        queryWrapper.eq("field_id", fieldId);
        return objectFieldRelationMapper.selectCount(queryWrapper) > 0;
    }
}

