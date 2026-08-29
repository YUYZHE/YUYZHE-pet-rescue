package com.yu.petrescue.animal.dto.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 机构端动物状态变更请求。
 */
@Data
public class OrgAnimalStatusReq {

    @NotNull(message = "目标状态不能为空")
    private Integer status;
}
