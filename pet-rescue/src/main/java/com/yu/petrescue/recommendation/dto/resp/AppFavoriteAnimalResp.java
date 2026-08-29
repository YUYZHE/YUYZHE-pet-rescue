package com.yu.petrescue.recommendation.dto.resp;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Data;

/**
 * App端收藏动物响应
 * <p>
 * 用于展示用户收藏的收藏动物列表，
 * 包含收藏记录ID、动物ID、关联动物基础数据、收藏时间等信息。
 * </p>
 */
@Data
public class AppFavoriteAnimalResp {

    /**
     * 收藏记录ID
     */
    private Long id;

    /**
     * 动物ID
     */
    private Long animalId;

    /**
     * 动物名称
     */
    private String name;

    /**
     * 物种（cat/dog/rabbit/bird/other）
     */
    private String species;

    /**
     * 品种
     */
    private String breed;

    /**
     * 年龄描述
     */
    private String age;

    /**
     * 性别描述
     */
    private String gender;

    /**
     * 体型
     */
    private String size;

    /**
     * 动物状态
     */
    private Integer status;

    /**
     * 动物状态文本
     */
    private String statusText;

    /**
     * 封面图片URL。保留该字段以便移动端列表与普通宠物列表使用同一渲染字段。
     */
    private String coverUrl;

    /**
     * 动物照片URL列表
     */
    private List<String> photoUrls;

    /**
     * 救助机构名称
     */
    private String organizationName;

    /**
     * 所在城市
     */
    private String city;

    /**
     * 收藏时间
     */
    private LocalDateTime actionAt;

    /**
     * 收藏时间别名，兼容移动端已有字段命名。
     */
    private LocalDateTime favoritedAt;
}
