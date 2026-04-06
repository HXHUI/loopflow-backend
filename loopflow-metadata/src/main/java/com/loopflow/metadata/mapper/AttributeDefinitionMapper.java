package com.loopflow.metadata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.metadata.entity.AttributeDefinition;
import org.apache.ibatis.annotations.Mapper;

/**
 * 属性定义Mapper接口
 */
@Mapper
public interface AttributeDefinitionMapper extends BaseMapper<AttributeDefinition> {
}
