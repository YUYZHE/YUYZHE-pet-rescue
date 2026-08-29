package com.yu.petrescue.common.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 包含逻辑删除字段的基类
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class BaseSoftDeleteEntity extends BaseTimeEntity {

    /**
     * 逻辑删除标记：0-未删除，1-已删除
     */
    @TableField(value = "is_deleted", fill = FieldFill.INSERT)
    @TableLogic
    private Integer isDeleted;
}
