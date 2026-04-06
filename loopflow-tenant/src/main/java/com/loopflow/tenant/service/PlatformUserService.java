package com.loopflow.tenant.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 平台用户管理服务
 * 负责创建和管理平台用户，用于租户登录各个应用系统
 */
@Service
public class PlatformUserService {

    @Autowired
    @Qualifier("platformJdbcTemplate")
    private JdbcTemplate platformJdbcTemplate;

    /**
     * 为租户创建平台管理员用户
     * 
     * @param tenantCode 租户代码
     * @param tenantName 租户名称
     * @param contactEmail 联系邮箱
     * @param contactPerson 联系人
     * @param contactPhone 联系电话
     * @param adminPassword 管理员密码
     * @return 创建的用户ID
     */
    @Transactional
    public String createTenantAdminUser(String tenantCode, String tenantName, String contactEmail, String contactPerson, String contactPhone, String adminPassword) {
        try {
            // 生成用户ID
            String userId = UUID.randomUUID().toString().replace("-", "");
            
            // 优先使用联系邮箱作为用户名，如果为空则使用租户代码生成
            String username;
            if (contactEmail != null && !contactEmail.trim().isEmpty()) {
                // 使用邮箱前缀作为用户名
                String emailPrefix = contactEmail.split("@")[0];
                username = generateUniqueUsername(emailPrefix);
            } else {
                // 使用租户代码生成用户名
                username = generateUniqueUsername(tenantCode);
            }
            
            // 使用表单中的密码
            String password = adminPassword;
            
            // 插入平台用户
            String insertUserSql = """
                INSERT INTO platform_users (
                    id, username, password_hash, email, real_name, phone, tenant_code, 
                    user_type, status, created_at, updated_at, created_by, updated_by
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            LocalDateTime now = LocalDateTime.now();
            platformJdbcTemplate.update(insertUserSql,
                userId,
                username,
                password, // 使用表单中的密码
                contactEmail,
                contactPerson != null ? contactPerson : "管理员",
                contactPhone,
                tenantCode,
                "TENANT_ADMIN", // 租户管理员
                "ACTIVE", // 激活状态
                now,
                now,
                "system",
                "system"
            );
            
            // 插入用户租户关联表
            String insertUserTenantSql = """
                INSERT INTO tenant_members (
                    id, tenant_code, user_id, user_type, status, 
                    created_at, updated_at, created_by, updated_by, deleted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            String userTenantId = UUID.randomUUID().toString().replace("-", "");
            platformJdbcTemplate.update(insertUserTenantSql,
                userTenantId,
                tenantCode,
                userId,
                "ADMIN", // 管理员类型
                "ACTIVE", // 激活状态
                now,
                now,
                "system",
                "system",
                0 // deleted字段，0表示未删除
            );
            
            return userId;
        } catch (Exception e) {
            throw new RuntimeException("创建平台用户失败: " + e.getMessage(), e);
        }
    }

    /**
     * 检查用户名是否已存在
     * 
     * @param username 用户名
     * @return true如果存在，false如果不存在
     */
    public boolean isUsernameExists(String username) {
        try {
            String sql = "SELECT COUNT(*) FROM platform_users WHERE username = ? AND deleted = 0";
            Integer count = platformJdbcTemplate.queryForObject(sql, Integer.class, username);
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 生成唯一的用户名
     * 
     * @param tenantCode 租户代码
     * @return 唯一的用户名
     */
    public String generateUniqueUsername(String tenantCode) {
        String baseUsername = tenantCode + "_admin";
        String username = baseUsername;
        int counter = 1;
        
        while (isUsernameExists(username)) {
            username = baseUsername + "_" + counter;
            counter++;
        }
        
        return username;
    }

    /**
     * 重置用户密码
     * 
     * @param userId 用户ID
     * @param newPassword 新密码
     * @return true如果成功，false如果失败
     */
    public boolean resetUserPassword(String userId, String newPassword) {
        try {
            String sql = "UPDATE platform_users SET password = ?, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = platformJdbcTemplate.update(sql, newPassword, LocalDateTime.now(), "system", userId);
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取租户的管理员用户信息
     * 
     * @param tenantCode 租户代码
     * @return 用户信息Map，包含username, email, realName, phone等
     */
    public java.util.Map<String, Object> getTenantAdminUser(String tenantCode) {
        try {
            String sql = """
                SELECT id, username, email, real_name, phone, status, created_at 
                FROM platform_users 
                WHERE tenant_code = ? AND user_type = 'TENANT_ADMIN' AND deleted = 0 
                ORDER BY created_at ASC 
                LIMIT 1
                """;
            
            return platformJdbcTemplate.queryForMap(sql, tenantCode);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 激活/停用用户
     * 
     * @param userId 用户ID
     * @param status 状态 (ACTIVE/INACTIVE)
     * @return true如果成功，false如果失败
     */
    public boolean updateUserStatus(String userId, String status) {
        try {
            String sql = "UPDATE platform_users SET status = ?, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = platformJdbcTemplate.update(sql, status, LocalDateTime.now(), "system", userId);
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取租户的所有成员
     * 
     * @param tenantCode 租户代码
     * @return 成员列表
     */
    public java.util.List<java.util.Map<String, Object>> getTenantMembers(String tenantCode) {
        try {
            String sql = """
                SELECT 
                    tm.id as member_id,
                    tm.user_type,
                    tm.status as member_status,
                    tm.created_at as joined_at,
                    pu.id as user_id,
                    pu.username,
                    pu.email,
                    pu.real_name,
                    pu.phone,
                    pu.status as user_status
                FROM tenant_members tm
                LEFT JOIN platform_users pu ON tm.user_id = pu.id
                WHERE tm.tenant_code = ? AND tm.deleted = 0 AND pu.deleted = 0
                ORDER BY tm.created_at ASC
                """;
            
            return platformJdbcTemplate.queryForList(sql, tenantCode);
        } catch (Exception e) {
            return new java.util.ArrayList<>();
        }
    }

    /**
     * 添加用户到租户
     * 
     * @param tenantCode 租户代码
     * @param userId 用户ID
     * @param userType 用户类型 (ADMIN/USER)
     * @return true如果成功，false如果失败
     */
    public boolean addUserToTenant(String tenantCode, String userId, String userType) {
        try {
            // 检查用户是否已经是租户成员
            String checkSql = "SELECT COUNT(*) FROM tenant_members WHERE tenant_code = ? AND user_id = ? AND deleted = 0";
            Integer count = platformJdbcTemplate.queryForObject(checkSql, Integer.class, tenantCode, userId);
            if (count != null && count > 0) {
                return false; // 用户已经是租户成员
            }
            
            String insertSql = """
                INSERT INTO tenant_members (
                    id, tenant_code, user_id, user_type, status, 
                    created_at, updated_at, created_by, updated_by, deleted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            String memberId = UUID.randomUUID().toString().replace("-", "");
            LocalDateTime now = LocalDateTime.now();
            
            platformJdbcTemplate.update(insertSql,
                memberId,
                tenantCode,
                userId,
                userType,
                "ACTIVE",
                now,
                now,
                "system",
                "system",
                0 // deleted字段，0表示未删除
            );
            
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从租户中移除用户
     * 
     * @param tenantCode 租户代码
     * @param userId 用户ID
     * @return true如果成功，false如果失败
     */
    public boolean removeUserFromTenant(String tenantCode, String userId) {
        try {
            String sql = "UPDATE tenant_members SET deleted = 1, updated_at = ?, updated_by = ? WHERE tenant_code = ? AND user_id = ? AND deleted = 0";
            int updated = platformJdbcTemplate.update(sql, LocalDateTime.now(), "system", tenantCode, userId);
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 更新用户在租户中的类型
     * 
     * @param tenantCode 租户代码
     * @param userId 用户ID
     * @param userType 新的用户类型
     * @return true如果成功，false如果失败
     */
    public boolean updateUserTypeInTenant(String tenantCode, String userId, String userType) {
        try {
            String sql = "UPDATE tenant_members SET user_type = ?, updated_at = ?, updated_by = ? WHERE tenant_code = ? AND user_id = ? AND deleted = 0";
            int updated = platformJdbcTemplate.update(sql, userType, LocalDateTime.now(), "system", tenantCode, userId);
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 创建平台用户
     * 
     * @param username 用户名
     * @param email 邮箱
     * @param phone 手机号
     * @param realName 真实姓名
     * @param password 密码
     * @param tenantCode 租户代码
     * @param userType 用户类型
     * @return 创建的用户ID
     */
    @Transactional
    public String createPlatformUser(String username, String email, String phone, String realName, String password, String tenantCode, String userType) {
        try {
            // 检查用户名是否已存在
            if (isUsernameExists(username)) {
                throw new RuntimeException("用户名已存在");
            }

            // 生成用户ID
            String userId = UUID.randomUUID().toString().replace("-", "");
            
            // 插入平台用户
            String insertUserSql = """
                INSERT INTO platform_users (
                    id, username, password_hash, email, real_name, phone, tenant_code, 
                    user_type, status, created_at, updated_at, created_by, updated_by, deleted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            LocalDateTime now = LocalDateTime.now();
            platformJdbcTemplate.update(insertUserSql,
                userId,
                username,
                password,
                email,
                realName,
                phone,
                tenantCode,
                userType,
                "ACTIVE",
                now,
                now,
                "system",
                "system",
                0 // deleted字段，0表示未删除
            );
            
            // 插入用户租户关联表
            String insertUserTenantSql = """
                INSERT INTO tenant_members (
                    id, tenant_code, user_id, user_type, status, 
                    created_at, updated_at, created_by, updated_by, deleted
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
            
            String userTenantId = UUID.randomUUID().toString().replace("-", "");
            platformJdbcTemplate.update(insertUserTenantSql,
                userTenantId,
                tenantCode,
                userId,
                userType,
                "ACTIVE",
                now,
                now,
                "system",
                "system",
                0 // deleted字段，0表示未删除
            );
            
            return userId;
        } catch (Exception e) {
            throw new RuntimeException("创建平台用户失败: " + e.getMessage(), e);
        }
    }

    /**
     * 更新用户信息
     * 
     * @param userId 用户ID
     * @param email 邮箱
     * @param phone 手机号
     * @param realName 真实姓名
     * @param status 状态
     * @return true如果成功，false如果失败
     */
    public boolean updateUserInfo(String userId, String email, String phone, String realName, String status) {
        try {
            StringBuilder sql = new StringBuilder("UPDATE platform_users SET updated_at = ?, updated_by = ?");
            java.util.List<Object> params = new java.util.ArrayList<>();
            params.add(LocalDateTime.now());
            params.add("system");
            
            if (email != null) {
                sql.append(", email = ?");
                params.add(email);
            }
            if (phone != null) {
                sql.append(", phone = ?");
                params.add(phone);
            }
            if (realName != null) {
                sql.append(", real_name = ?");
                params.add(realName);
            }
            if (status != null) {
                sql.append(", status = ?");
                params.add(status);
            }
            
            sql.append(" WHERE id = ? AND deleted = 0");
            params.add(userId);
            
            int updated = platformJdbcTemplate.update(sql.toString(), params.toArray());
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 删除用户
     * 
     * @param userId 用户ID
     * @return true如果成功，false如果失败
     */
    public boolean deleteUser(String userId) {
        try {
            // 软删除平台用户
            String sql = "UPDATE platform_users SET deleted = 1, updated_at = ?, updated_by = ? WHERE id = ? AND deleted = 0";
            int updated = platformJdbcTemplate.update(sql, LocalDateTime.now(), "system", userId);
            
            // 软删除租户成员关联
            String memberSql = "UPDATE tenant_members SET deleted = 1, updated_at = ?, updated_by = ? WHERE user_id = ? AND deleted = 0";
            platformJdbcTemplate.update(memberSql, LocalDateTime.now(), "system", userId);
            
            return updated > 0;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 获取用户详情
     * 
     * @param userId 用户ID
     * @return 用户信息Map
     */
    public java.util.Map<String, Object> getUserDetail(String userId) {
        try {
            String sql = """
                SELECT 
                    pu.id, pu.username, pu.email, pu.real_name, pu.phone, 
                    pu.status, pu.user_type, pu.created_at,
                    tm.user_type as member_type, tm.status as member_status
                FROM platform_users pu
                LEFT JOIN tenant_members tm ON pu.id = tm.user_id AND tm.deleted = 0
                WHERE pu.id = ? AND pu.deleted = 0
                """;
            
            return platformJdbcTemplate.queryForMap(sql, userId);
        } catch (Exception e) {
            return null;
        }
    }
}
