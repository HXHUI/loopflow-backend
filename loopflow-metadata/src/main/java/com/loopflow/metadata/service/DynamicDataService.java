package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.loopflow.metadata.entity.ObjectData;
import com.loopflow.metadata.entity.ObjectDefinition;
import com.loopflow.metadata.mapper.ObjectDataMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态数据存储服务
 */
@Service
public class DynamicDataService {
    
    @Autowired
    private ObjectDataMapper objectDataMapper;
    
    @Autowired
    private ObjectDefinitionService objectDefinitionService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    /**
     * 创建对象数据
     */
    public ObjectData createData(String objectCode, Map<String, Object> data) {
        // 获取对象定义（使用code查询）
        ObjectDefinition objectDefinition = objectDefinitionService.getObjectDefinitionByCode(objectCode);
        if (objectDefinition == null) {
            throw new RuntimeException("对象定义不存在: " + objectCode);
        }
        
        // 分离核心字段和自定义字段
        Map<String, Object> coreData = new HashMap<>();
        Map<String, Object> customData = new HashMap<>();
        
        // 这里简化处理，将所有数据都作为自定义字段
        // 实际实现中需要根据对象定义来区分核心字段和自定义字段
        customData.putAll(data);
        
        // 创建对象数据实体
        ObjectData objectData = new ObjectData();
        // 注意：三层架构中数据通过Schema隔离，ObjectData表可能不存在objectDefinitionId字段
        // 这里暂时使用objectName字段存储code
        objectData.setObjectName(objectCode);
        objectData.setStatus("ACTIVE");
        objectData.setCreatedBy("system"); // 实际应该从用户上下文获取
        objectData.setUpdatedBy("system");
        objectData.setCreatedAt(LocalDateTime.now());
        objectData.setUpdatedAt(LocalDateTime.now());
        
        try {
            // 注意：三层架构中，数据直接存储在data字段（JSONB格式）
            objectData.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("数据序列化失败", e);
        }
        
        objectDataMapper.insert(objectData);
        return objectData;
    }
    
    /**
     * 根据ID获取对象数据
     */
    public ObjectData getData(String id) {
        return objectDataMapper.selectById(id);
    }
    
    /**
     * 根据对象编码获取数据列表（数据通过Schema隔离，无需tenantId过滤）
     */
    public List<ObjectData> listData(String objectCode, int page, int size) {
        Page<ObjectData> pageParam = new Page<>(page, size);
        QueryWrapper<ObjectData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_name", objectCode); // 使用objectName字段存储code
        queryWrapper.orderByDesc("created_at");
        
        Page<ObjectData> result = objectDataMapper.selectPage(pageParam, queryWrapper);
        return result.getRecords();
    }
    
    /**
     * 更新对象数据（数据通过Schema隔离，无需tenantId验证）
     */
    public ObjectData updateData(String id, Map<String, Object> data) {
        ObjectData objectData = getData(id);
        if (objectData == null) {
            throw new RuntimeException("数据不存在");
        }
        
        try {
            objectData.setData(objectMapper.writeValueAsString(data));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("数据序列化失败", e);
        }
        
        objectData.setUpdatedAt(LocalDateTime.now());
        objectData.setUpdatedBy("system");
        
        objectDataMapper.updateById(objectData);
        return objectData;
    }
    
    /**
     * 删除对象数据（数据通过Schema隔离，无需tenantId验证）
     */
    public boolean deleteData(String id) {
        return objectDataMapper.deleteById(id) > 0;
    }
    
    /**
     * 根据条件查询数据（数据通过Schema隔离，无需tenantId过滤）
     */
    public List<ObjectData> queryData(String objectCode, Map<String, Object> conditions) {
        QueryWrapper<ObjectData> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_name", objectCode); // 使用objectName字段存储code
        
        // 添加查询条件（在data字段的JSON中搜索）
        for (Map.Entry<String, Object> entry : conditions.entrySet()) {
            queryWrapper.like("data", "\"" + entry.getKey() + "\":\"" + entry.getValue() + "\"");
        }
        
        queryWrapper.orderByDesc("created_at");
        return objectDataMapper.selectList(queryWrapper);
    }
}
