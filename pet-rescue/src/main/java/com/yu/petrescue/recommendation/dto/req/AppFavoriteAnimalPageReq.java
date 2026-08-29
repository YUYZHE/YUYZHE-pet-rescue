package com.yu.petrescue.recommendation.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App端收藏动物分页请求
 * <p>
 * 用于分页查询当前用户的收藏动物列表。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppFavoriteAnimalPageReq extends PageQuery {
}
