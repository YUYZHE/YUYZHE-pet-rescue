package com.yu.petrescue.chat.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端聊天会话分页请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgChatSessionPageReq extends PageQuery {

    /**
     * 当前管理的机构ID。
     */
    @NotNull(message = "organizationId不能为空")
    @Positive(message = "organizationId必须大于0")
    private Long organizationId;

    /**
     * 会话状态：0=已关闭，1=进行中。
     */
    private Integer status;
}
