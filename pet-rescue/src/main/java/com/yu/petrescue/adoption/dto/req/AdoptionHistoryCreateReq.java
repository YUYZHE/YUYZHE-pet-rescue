package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养状态流转历史创建请求
 */
@Data
public class AdoptionHistoryCreateReq {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @NotNull
    private Long applicationId;

    /**
     * 原状态
     */
    private Integer fromStatus;

    /**
     * 新状态
     */
    @NotNull
    private Integer toStatus;

    /**
     * 操作人ID（逻辑关联 pr_user.id）
     */
    private Long operatorId;

    /**
     * 操作备注
     */
    private String operationNote;

    /**
     * 操作时间
     */
    @NotNull
    private LocalDateTime operationAt;

}
