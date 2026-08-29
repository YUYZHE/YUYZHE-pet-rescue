package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养状态流转历史响应对象
 */
@Data
public class AdoptionHistoryResp {

    /**
     * 历史记录主键
     */
    private Long id;

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    private Long applicationId;

    /**
     * 原状态
     */
    private Integer fromStatus;

    /**
     * 新状态
     */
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
    private LocalDateTime operationAt;

}
