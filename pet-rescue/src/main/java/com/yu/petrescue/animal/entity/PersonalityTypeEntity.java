package com.yu.petrescue.animal.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 宠物性格类型字典实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_personality_type")
public class PersonalityTypeEntity extends BaseSoftDeleteEntity {

    /**
     * 性格类型名称（唯一）
     */
    @TableField("name")
    private String name;

    /**
     * 性格类型说明
     */
    @TableField("description")
    private String description;

}
