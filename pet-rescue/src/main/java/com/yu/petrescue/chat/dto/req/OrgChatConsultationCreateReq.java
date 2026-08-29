package com.yu.petrescue.chat.dto.req;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 机构端创建或复用领养咨询会话请求。
 */
@Data
public class OrgChatConsultationCreateReq {

    /**
     * 当前机构ID。
     */
    @NotNull(message = "organizationId不能为空")
    @Positive(message = "organizationId必须大于0")
    private Long organizationId;

    /**
     * 领养申请ID。
     */
    @NotNull(message = "applicationId不能为空")
    @Positive(message = "applicationId必须大于0")
    private Long applicationId;

    /**
     * 申请人用户ID。
     */
    @NotNull(message = "userId不能为空")
    @Positive(message = "userId必须大于0")
    private Long userId;

    /**
     * 关联动物ID。
     */
    @NotNull(message = "animalId不能为空")
    @Positive(message = "animalId必须大于0")
    private Long animalId;
}
