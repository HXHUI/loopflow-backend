package com.loopflow.metadata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.metadata.entity.TenantMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户成员Mapper
 */
@Mapper
public interface TenantMemberMapper extends BaseMapper<TenantMember> {
}
