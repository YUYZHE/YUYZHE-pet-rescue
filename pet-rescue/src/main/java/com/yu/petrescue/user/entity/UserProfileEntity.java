package com.yu.petrescue.user.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 用户画像扩展信息实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_user_profile")
public class UserProfileEntity extends BaseSoftDeleteEntity {

    /**
     * 用户ID（逻辑关联 pr_user.id）
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 真实姓名
     */
    @TableField("real_name")
    private String realName;

    /**
     * 用户头像（存ObjectName）
     */
    @TableField("avatar")
    private String avatar;

    /**
     * 性别: M/F/O
     */
    @TableField("gender")
    private String gender;

    /**
     * 出生日期
     */
    @TableField("birth_date")
    private LocalDate birthDate;

    /**
     * 职业
     */
    @TableField("occupation")
    private String occupation;

    /**
     * 省份
     */
    @TableField("province")
    private String province;

    /**
     * 城市
     */
    @TableField("city")
    private String city;

    /**
     * 详细地址
     */
    @TableField("address")
    private String address;

    /**
     * 偏好物种: cat/dog/any
     */
    @TableField("preferred_species")
    private String preferredSpecies;

    /**
     * 偏好体型: small/medium/large/any
     */
    @TableField("preferred_size")
    private String preferredSize;

    /**
     * 用户活动量: 1=低,2=中,3=高
     */
    @TableField("activity_level")
    private Integer activityLevel;

    /**
     * 养宠经验: 0=无,1=少量,2=丰富
     */
    @TableField("pet_experience_level")
    private Integer petExperienceLevel;

    /**
     * 住房类型: 1=公寓,2=住宅,3=带院
     */
    @TableField("housing_type")
    private Integer housingType;

    /**
     * 每日照护时间: 1=少,2=中,3=多
     */
    @TableField("care_time_level")
    private Integer careTimeLevel;

    /**
     * 住房面积/户型
     */
    @TableField("home_size")
    private String homeSize;

    /**
     * 养宠经验
     */
    @TableField("pet_experience")
    private String petExperience;

    /**
     * 日常活动量
     */
    @TableField("daily_activity")
    private String dailyActivity;

    /**
     * 家庭中是否有儿童
     */
    @TableField("has_children")
    private Integer hasChildren;

    /**
     * 家庭中是否有老人
     */
    @TableField("has_elderly")
    private Integer hasElderly;

    /**
     * 兴趣爱好（逗号分隔）
     */
    @TableField("hobbies")
    private String hobbies;

}
