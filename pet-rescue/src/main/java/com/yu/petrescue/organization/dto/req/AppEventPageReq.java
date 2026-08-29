package com.yu.petrescue.organization.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * App端公益活动分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppEventPageReq extends PageQuery {

    /**
     * 活动状态：0-未开始，1-进行中，2-已结束，3-已取消。
     */
    private Integer status;

    /**
     * 活动类型：0-普通公益，1-志愿服务，2-领养宣传。
     */
    private Integer eventType;

    /**
     * 标题、地点、机构名关键字。
     */
    private String keyword;
}
