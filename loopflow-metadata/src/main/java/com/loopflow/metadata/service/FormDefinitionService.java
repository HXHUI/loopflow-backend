package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.entity.FormDefinition;
import com.loopflow.metadata.entity.FormFieldConfig;
import com.loopflow.metadata.mapper.FormDefinitionMapper;
import com.loopflow.metadata.mapper.FormFieldConfigMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 表单定义服务
 */
@Service
public class FormDefinitionService {
    
    @Autowired
    private FormDefinitionMapper formDefinitionMapper;
    
    @Autowired
    private FormFieldConfigMapper formFieldConfigMapper;
    
    /**
     * 创建表单定义
     */
    public FormDefinition createFormDefinition(FormDefinition formDefinition) {
        formDefinition.setId(null);
        formDefinition.setCreatedAt(LocalDateTime.now());
        formDefinition.setUpdatedAt(LocalDateTime.now());
        
        if (formDefinition.getStatus() == null || formDefinition.getStatus().isEmpty()) {
            formDefinition.setStatus("ACTIVE");
        }
        
        formDefinitionMapper.insert(formDefinition);
        return formDefinition;
    }
    
    /**
     * 根据ID获取表单定义
     */
    public FormDefinition getFormDefinition(Long id) {
        return formDefinitionMapper.selectById(id);
    }
    
    /**
     * 根据对象ID和表单类型获取表单定义
     */
    public FormDefinition getFormByObjectAndType(Long objectDefinitionId, String formType) {
        QueryWrapper<FormDefinition> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("object_definition_id", objectDefinitionId);
        queryWrapper.eq("form_type", formType);
        queryWrapper.eq("status", "ACTIVE");
        return formDefinitionMapper.selectOne(queryWrapper);
    }
    
    /**
     * 更新表单定义
     */
    public FormDefinition updateFormDefinition(FormDefinition formDefinition) {
        formDefinition.setUpdatedAt(LocalDateTime.now());
        formDefinitionMapper.updateById(formDefinition);
        return formDefinition;
    }
    
    /**
     * 删除表单定义
     */
    public boolean deleteFormDefinition(Long id) {
        // 先删除关联的字段配置
        QueryWrapper<FormFieldConfig> fieldQueryWrapper = new QueryWrapper<>();
        fieldQueryWrapper.eq("form_definition_id", id);
        formFieldConfigMapper.delete(fieldQueryWrapper);
        
        // 再删除表单定义
        return formDefinitionMapper.deleteById(id) > 0;
    }
    
    /**
     * 创建表单字段配置
     */
    public FormFieldConfig createFormFieldConfig(FormFieldConfig formFieldConfig) {
        formFieldConfig.setId(null);
        formFieldConfig.setCreatedAt(LocalDateTime.now());
        formFieldConfig.setUpdatedAt(LocalDateTime.now());
        
        formFieldConfigMapper.insert(formFieldConfig);
        return formFieldConfig;
    }
    
    /**
     * 根据表单ID获取字段配置列表
     */
    public List<FormFieldConfig> getFormFieldConfigs(Long formDefinitionId) {
        QueryWrapper<FormFieldConfig> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("form_definition_id", formDefinitionId);
        queryWrapper.orderByAsc("row_number", "column_number", "sort_order");
        return formFieldConfigMapper.selectList(queryWrapper);
    }
    
    /**
     * 更新表单字段配置
     */
    public FormFieldConfig updateFormFieldConfig(FormFieldConfig formFieldConfig) {
        formFieldConfig.setUpdatedAt(LocalDateTime.now());
        formFieldConfigMapper.updateById(formFieldConfig);
        return formFieldConfig;
    }
    
    /**
     * 删除表单字段配置
     */
    public boolean deleteFormFieldConfig(Long id) {
        return formFieldConfigMapper.deleteById(id) > 0;
    }
}
