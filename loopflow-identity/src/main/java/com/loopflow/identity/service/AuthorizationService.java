package com.loopflow.identity.service;

import com.loopflow.identity.entity.User;
import com.loopflow.identity.entity.Role;
import com.loopflow.identity.entity.Permission;

/**
 * 授权服务
 * 实现用户授权和权限验证功能
 */
public interface AuthorizationService {
    
    /**
     * 检查用户权限
     */
    boolean hasPermission(String userId, String resource, String action);
    
    /**
     * 获取用户角色
     */
    java.util.List<Role> getUserRoles(String userId);
    
    /**
     * 获取角色权限
     */
    java.util.List<Permission> getRolePermissions(String roleId);
    
    /**
     * 分配角色给用户
     */
    void assignRoleToUser(String userId, String roleId);
    
    /**
     * 撤销用户角色
     */
    void revokeRoleFromUser(String userId, String roleId);
}
