package com.loopflow.tenant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.tenant.entity.TenantConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户配置Mapper接口
 */
@Mapper
public interface TenantConfigMapper extends BaseMapper<TenantConfig> {
}
