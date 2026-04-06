-- 默认权限点（幂等插入）
INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_user_view', '查看用户', 'user:view', 'user', 'view', '查看用户信息', 'USER')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_user_create', '创建用户', 'user:create', 'user', 'create', '创建新用户', 'USER')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_user_edit', '编辑用户', 'user:edit', 'user', 'edit', '编辑用户信息', 'USER')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_user_delete', '删除用户', 'user:delete', 'user', 'delete', '删除用户', 'USER')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_dept_view', '查看部门', 'department:view', 'department', 'view', '查看部门信息', 'DEPARTMENT')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_dept_create', '创建部门', 'department:create', 'department', 'create', '创建新部门', 'DEPARTMENT')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_dept_edit', '编辑部门', 'department:edit', 'department', 'edit', '编辑部门信息', 'DEPARTMENT')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_dept_delete', '删除部门', 'department:delete', 'department', 'delete', '删除部门', 'DEPARTMENT')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_role_view', '查看角色', 'role:view', 'role', 'view', '查看角色信息', 'ROLE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_role_create', '创建角色', 'role:create', 'role', 'create', '创建新角色', 'ROLE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_role_edit', '编辑角色', 'role:edit', 'role', 'edit', '编辑角色信息', 'ROLE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_role_delete', '删除角色', 'role:delete', 'role', 'delete', '删除角色', 'ROLE')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_permission_view', '查看权限', 'permission:view', 'permission', 'view', '查看权限信息', 'PERMISSION')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_metadata_view', '查看元数据', 'metadata:view', 'metadata', 'view', '查看元数据信息', 'METADATA')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_metadata_create', '创建元数据', 'metadata:create', 'metadata', 'create', '创建元数据', 'METADATA')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_metadata_edit', '编辑元数据', 'metadata:edit', 'metadata', 'edit', '编辑元数据', 'METADATA')
ON CONFLICT (id) DO NOTHING;

INSERT INTO sys_permissions (id, permission_name, permission_code, resource, action, description, category)
VALUES ('perm_metadata_delete', '删除元数据', 'metadata:delete', 'metadata', 'delete', '删除元数据', 'METADATA')
ON CONFLICT (id) DO NOTHING;
