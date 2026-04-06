package com.loopflow.tenant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.tenant.entity.Tenant;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户Mapper接口
 */
@Mapper
public interface TenantMapper extends BaseMapper<Tenant> {
}
