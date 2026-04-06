package com.loopflow.metadata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.metadata.entity.ObjectFieldRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 对象-字段关系 Mapper
 */
@Mapper
public interface ObjectFieldRelationMapper extends BaseMapper<ObjectFieldRelation> {
}

