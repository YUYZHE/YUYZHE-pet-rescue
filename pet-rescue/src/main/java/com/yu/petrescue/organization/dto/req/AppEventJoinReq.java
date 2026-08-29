package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * App端活动报名请求。
 */
@Data
public class AppEventJoinReq {

    /**
     * 参与角色：默认 attendee，志愿者活动可传 volunteer。
     */
    @Size(max = 20, message = "参与角色不能超过20个字符")
    private String roleName;

    /**
     * 报名备注。
     */
    @Size(max = 200, message = "报名备注不能超过200个字符")
    private String remark;
}
