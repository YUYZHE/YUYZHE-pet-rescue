package com.yu.petrescue.organization.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yu.petrescue.common.entity.BaseSoftDeleteEntity;
import java.math.BigDecimal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 救助机构信息实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pr_organization")
public class OrganizationEntity extends BaseSoftDeleteEntity {

    /**
     * 机构名称（唯一）
     */
    @TableField("name")
    private String name;

    /**
     * 机构类型
     */
    @TableField("type")
    private String type;

    /**
     * 机构资质编号（唯一，可空）
     */
    @TableField("license_code")
    private String licenseCode;

    /**
     * 联系人
     */
    @TableField("contact_name")
    private String contactName;

    /**
     * 联系电话
     */
    @TableField("contact_phone")
    private String contactPhone;

    /**
     * 联系邮箱
     */
    @TableField("contact_email")
    private String contactEmail;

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
     * 机构纬度
     */
    @TableField("latitude")
    private BigDecimal latitude;

    /**
     * 机构经度
     */
    @TableField("longitude")
    private BigDecimal longitude;

    /**
     * 机构简介
     */
    @TableField("introduction")
    private String introduction;

    /**
     * 0=pending,1=active,2=disabled
     */
    @TableField("status")
    private Integer status;

}
