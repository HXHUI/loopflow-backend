package com.loopflow.metadata.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.loopflow.metadata.entity.TenantMember;
import com.loopflow.metadata.mapper.TenantMemberMapper;
import com.loopflow.metadata.service.TenantMemberService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 租户成员服务实现
 */
@Service
public class TenantMemberServiceImpl extends ServiceImpl<TenantMemberMapper, TenantMember> implements TenantMemberService {
    
    @Override
    public List<TenantMember> findByTenantId(String tenantId) {
        QueryWrapper<TenantMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_id", tenantId);
        queryWrapper.eq("status", "ACTIVE");
        return list(queryWrapper);
    }
    
    @Override
    public List<TenantMember> findByUserId(String userId) {
        QueryWrapper<TenantMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_id", userId);
        queryWrapper.eq("status", "ACTIVE");
        return list(queryWrapper);
    }
    
    @Override
    public boolean addUserToTenant(String tenantId, String userId, String role) {
        TenantMember tenantMember = new TenantMember();
        tenantMember.setTenantId(tenantId);
        tenantMember.setUserId(userId);
        tenantMember.setRole(role);
        tenantMember.setStatus("ACTIVE");
        return save(tenantMember);
    }
    
    @Override
    public boolean removeUserFromTenant(String tenantId, String userId) {
        QueryWrapper<TenantMember> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("tenant_id", tenantId);
        queryWrapper.eq("user_id", userId);
        return remove(queryWrapper);
    }
}
