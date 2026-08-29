package com.yu.petrescue.recommendation.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App端推荐分页请求
 * <p>
 * 用于分页查询推荐动物列表，支持强制刷新标志。
 * 当refresh=true时，会重新计算推荐结果而不是使用缓存数据。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppRecommendationPageReq extends PageQuery {

    /**
     * 是否强制重新计算推荐结果
     * <p>
     * false（默认）：优先使用数据库中的推荐缓存结果；
     * true：忽略缓存，基于用户最新画像和行为数据重新计算推荐结果。
     * </p>
     */
    private Boolean refresh = false;

    /**
     * 用户本次选择的城市，仅用于当前推荐查询，不写入用户画像。
     */
    @Size(max = 50)
    private String city;

    /**
     * 用户本次定位纬度。
     */
    @DecimalMin(value = "-90.0", message = "纬度不能小于 -90")
    @DecimalMax(value = "90.0", message = "纬度不能大于 90")
    private BigDecimal latitude;

    /**
     * 用户本次定位经度。
     */
    @DecimalMin(value = "-180.0", message = "经度不能小于 -180")
    @DecimalMax(value = "180.0", message = "经度不能大于 180")
    private BigDecimal longitude;
}
