package com.yu.petrescue.animal.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端动物分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAnimalPageReq extends PageQuery {

    /** 物种筛选（猫/狗/其他） */
    private String species;

    /** 状态筛选（0=草稿,1=可领养,2=已预约,3=试养中,4=已领养,5=已下架） */
    private Integer status;

    /** 关键词搜索（名称/品种） */
    private String keyword;
}
