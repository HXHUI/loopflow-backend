package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 租户成员实体 - 匹配新架构
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("tenant_members")
public class TenantMember {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 租户ID
     */
    private String tenantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 角色
     */
    private String role;

    /**
     * 部门
     */
    private String department;

    /**
     * 职位
     */
    private String position;

    /**
     * 状态
     */
    private String status;

    /**
     * 加入时间
     */
    private LocalDateTime joinedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 更新人
     */
    private String updatedBy;

    public TenantMember() {}

    public TenantMember(String tenantId, String userId, String role) {
        this.tenantId = tenantId;
        this.userId = userId;
        this.role = role;
        this.status = "ACTIVE";
    }
}
