-- ============================================
-- 租户Schema创建脚本 - 三层分离架构
-- ============================================

-- ========== 第一层：字段定义层 (Field Layer) - 全局字段库 ==========
CREATE TABLE IF NOT EXISTS field_definitions (
    id VARCHAR(50) PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    data_type VARCHAR(50) NOT NULL,
    data_format VARCHAR(100),
    validation_rules JSONB,
    computed_expression JSONB,
    default_value VARCHAR(500),
    reference_object_type VARCHAR(100),
    reference_display_field VARCHAR(100),
    category VARCHAR(100),
    tags JSONB,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 字段定义表索引
CREATE INDEX IF NOT EXISTS idx_field_code ON field_definitions (code);
CREATE INDEX IF NOT EXISTS idx_field_category ON field_definitions (category);
CREATE INDEX IF NOT EXISTS idx_field_tags ON field_definitions USING GIN(tags);
CREATE INDEX IF NOT EXISTS idx_field_validation ON field_definitions USING GIN(validation_rules);

-- ========== 第二层：业务对象层 (Object Layer) ==========
-- 2.1 业务对象定义表
CREATE TABLE IF NOT EXISTS object_definitions (
    id VARCHAR(50) PRIMARY KEY,
    code VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    category VARCHAR(50),
    object_category VARCHAR(50) DEFAULT 'MASTER',
    parent_object_type VARCHAR(100),
    detail_config JSONB,
    workflow_definition_key VARCHAR(255),
    workflow_enabled BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 对象定义表索引
CREATE INDEX IF NOT EXISTS idx_object_code ON object_definitions(code);
CREATE INDEX IF NOT EXISTS idx_object_category ON object_definitions(category);
CREATE INDEX IF NOT EXISTS idx_object_type ON object_definitions(object_category);

-- 2.2 对象字段关联表 (引用全局字段库)
CREATE TABLE IF NOT EXISTS object_field_relations (
    id VARCHAR(50) PRIMARY KEY,
    object_id VARCHAR(50) NOT NULL,
    field_id VARCHAR(50) NOT NULL,
    is_required BOOLEAN DEFAULT FALSE,
    is_unique BOOLEAN DEFAULT FALSE,
    is_readonly BOOLEAN DEFAULT FALSE,
    is_hidden BOOLEAN DEFAULT FALSE,
    default_value VARCHAR(500),
    validation_rules JSONB,
    display_name VARCHAR(100),
    display_order INT DEFAULT 0,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (object_id, field_id),
    FOREIGN KEY (object_id) REFERENCES object_definitions(id) ON DELETE CASCADE,
    FOREIGN KEY (field_id) REFERENCES field_definitions(id) ON DELETE CASCADE
);

-- 对象字段关联表索引
CREATE INDEX IF NOT EXISTS idx_object_field_object ON object_field_relations(object_id);
CREATE INDEX IF NOT EXISTS idx_object_field_field ON object_field_relations(field_id);

-- ========== 第三层：表单布局层 (Layout Layer) ==========
CREATE TABLE IF NOT EXISTS form_layouts (
    id VARCHAR(50) PRIMARY KEY,
    object_type VARCHAR(100) NOT NULL,
    layout_type VARCHAR(50) NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    layout_config JSONB NOT NULL,
    version INT DEFAULT 1,
    is_active BOOLEAN DEFAULT TRUE,
    is_default BOOLEAN DEFAULT FALSE,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 表单布局表索引
CREATE INDEX IF NOT EXISTS idx_form_layout_object ON form_layouts(object_type);
CREATE INDEX IF NOT EXISTS idx_form_layout_type ON form_layouts(layout_type);
CREATE INDEX IF NOT EXISTS idx_form_layout_active ON form_layouts(is_active);

