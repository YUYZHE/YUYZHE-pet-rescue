package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端回访记录分页请求。
 */
@Data
public class OrgAdoptionCheckinPageReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    /**
     * 领养申请状态；为空时查询全部存在回访的申请。
     */
    private Integer status;

    /**
     * 搜索动物名、申请人、手机号或回访内容。
     */
    private String keyword;

    @Positive(message = "pageNo must be greater than 0")
    private Long pageNo = 1L;

    @Positive(message = "pageSize must be greater than 0")
    private Long pageSize = 10L;
}
