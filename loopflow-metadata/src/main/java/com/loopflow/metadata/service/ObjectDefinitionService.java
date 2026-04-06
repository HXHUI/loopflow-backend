package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.context.TenantContextHolder;
import com.loopflow.metadata.entity.ObjectDefinition;
import com.loopflow.metadata.mapper.ObjectDefinitionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 对象定义管理服务
 */
@Service
public class ObjectDefinitionService {
    
    @Autowired
    private ObjectDefinitionMapper objectDefinitionMapper;
    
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
     * 创建对象定义
     */
    public ObjectDefinition createObjectDefinition(ObjectDefinition objectDefinition) {
        setSearchPath();
        // 生成ID（如果没有提供）
        if (objectDefinition.getId() == null) {
            objectDefinition.setId(UUID.randomUUID().toString().replace("-", ""));
        }
        
        // code 为空则自动生成；同时保证唯一
        if (objectDefinition.getCode() == null || objectDefinition.getCode().trim().isEmpty()) {
            String base = toSlug(objectDefinition.getName());
            if (base == null || base.isEmpty()) {
                base = ("obj_" + objectDefinition.getId()).toLowerCase();
            }
            String candidate = base;
            int i = 1;
            while (existsCode(candidate)) {
                i++;
                candidate = base + "_" + i;
            }
            objectDefinition.setCode(candidate);
        }
        
        objectDefinition.setCreatedAt(LocalDateTime.now());
        objectDefinition.setUpdatedAt(LocalDateTime.now());
        
        // 如果没有设置状态，默认为ACTIVE
        if (objectDefinition.getStatus() == null || objectDefinition.getStatus().isEmpty()) {
            objectDefinition.setStatus("ACTIVE");
        }
        
        objectDefinitionMapper.insert(objectDefinition);
        return objectDefinition;
    }

    private boolean existsCode(String code) {
        QueryWrapper<ObjectDefinition> qw = new QueryWrapper<>();
        qw.eq("code", code);
        return objectDefinitionMapper.selectCount(qw) > 0;
    }

    private String toSlug(String name) {
        if (name == null) return null;
        String s = name.trim().toLowerCase();
        // 替换中文等非ASCII为下划线，合并多个下划线
        s = s.replaceAll("[^a-z0-9]+", "_");
        s = s.replaceAll("_+", "_");
        s = s.replaceAll("^_+|_+$", "");
        if (s.length() > 50) s = s.substring(0, 50);
        return s;
    }
    
    /**
     * 根据ID获取对象定义
     */
    public ObjectDefinition getObjectDefinition(String id) {
        setSearchPath();
        return objectDefinitionMapper.selectById(id);
    }
    
    /**
     * 根据对象编码获取对象定义
     */
    public ObjectDefinition getObjectDefinitionByCode(String code) {
        setSearchPath();
        QueryWrapper<ObjectDefinition> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("code", code);
        return objectDefinitionMapper.selectOne(queryWrapper);
    }
    
    /**
     * 列出所有对象定义（数据通过Schema隔离，无需tenant_id过滤）
     */
    public List<ObjectDefinition> listObjectDefinitions() {
        setSearchPath();
        QueryWrapper<ObjectDefinition> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByDesc("created_at");
        return objectDefinitionMapper.selectList(queryWrapper);
    }
    
    /**
     * 更新对象定义
     */
    public ObjectDefinition updateObjectDefinition(ObjectDefinition objectDefinition) {
        setSearchPath();
        objectDefinition.setUpdatedAt(LocalDateTime.now());
        objectDefinitionMapper.updateById(objectDefinition);
        return objectDefinition;
    }
    
    /**
     * 删除对象定义（数据通过Schema隔离，无需tenant_id验证）
     */
    public boolean deleteObjectDefinition(String id) {
        setSearchPath();
        return objectDefinitionMapper.deleteById(id) > 0;
    }
}
