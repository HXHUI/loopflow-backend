package com.loopflow.metadata.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.loopflow.metadata.entity.PlatformUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 平台用户Mapper
 */
@Mapper
public interface PlatformUserMapper extends BaseMapper<PlatformUser> {
}
