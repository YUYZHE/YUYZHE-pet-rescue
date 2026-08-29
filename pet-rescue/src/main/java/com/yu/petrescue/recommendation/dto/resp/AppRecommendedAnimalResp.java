package com.yu.petrescue.recommendation.dto.resp;

import java.math.BigDecimal;
import java.util.List;
import lombok.Data;

/**
 * App端推荐动物响应
 * <p>
 * 用于展示推荐动物卡片，包含动物基础信息、
 * 推荐评分、匹配度百分比、推荐理由和匹配标签。
 * </p>
 */
@Data
public class AppRecommendedAnimalResp {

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
     * 性别描述
     */
    private String gender;

    /**
     * 年龄描述
     */
    private String ageText;

    /**
     * 体型描述
     */
    private String size;

    /**
     * 动物状态（0=待审核,1=可领养,2=审核中,3=已领养,4=已撤销）
     */
    private Integer status;

    /**
     * 动物状态文本
     */
    private String statusText;

    /**
     * 救助机构ID
     */
    private Long organizationId;

    /**
     * 救助机构名称
     */
    private String organizationName;

    /**
     * 救助机构所在城市
     */
    private String city;

    /**
     * 基于本次定位计算出的距离，单位km
     */
    private BigDecimal distanceKm;

    /**
     * 动物封面图URL
     */
    private String coverUrl;

    /**
     * 推荐评分（0~1之间）
     */
    private BigDecimal score;

    /**
     * 匹配度百分比（0~100）
     */
    private Integer matchPercent;

    /**
     * 推荐理由摘要
     */
    private String reason;

    /**
     * 匹配标签列表（如"物种偏好"、"同城便利"等）
     */
    private List<String> tags;
}
