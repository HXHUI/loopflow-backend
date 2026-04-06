package com.loopflow.metadata.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("object_list_configs")
public class ObjectListConfig {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;
    private String objectId;
    private String listKey;
    private String name;
    private Boolean isDefault;
    // JSONB as String
    private String options;
    private String columns;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


