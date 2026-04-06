package com.loopflow.metadata.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.loopflow.metadata.entity.IndustryTemplate;
import com.loopflow.metadata.mapper.IndustryTemplateMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行业模板服务
 */
@Service
public class IndustryTemplateService {
    
    @Autowired
    private IndustryTemplateMapper industryTemplateMapper;
    
    /**
     * 获取所有行业模板
     */
    public List<IndustryTemplate> listTemplates() {
        return industryTemplateMapper.selectList(null);
    }
    
    /**
     * 根据ID获取行业模板
     */
    public IndustryTemplate getTemplateById(String templateId) {
        return industryTemplateMapper.selectById(templateId);
    }
    
    /**
     * 根据代码获取行业模板
     */
    public IndustryTemplate getTemplateByCode(String templateCode) {
        QueryWrapper<IndustryTemplate> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("template_code", templateCode);
        return industryTemplateMapper.selectOne(queryWrapper);
    }
}
