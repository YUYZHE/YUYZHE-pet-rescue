package com.yu.petrescue.donation.dto.req;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端保存捐赠项目请求。
 */
@Data
public class OrgDonationCampaignSaveReq {

    @NotNull(message = "organizationId 不能为空")
    @Positive(message = "organizationId 必须大于0")
    private Long organizationId;

    @NotBlank(message = "项目标题不能为空")
    @Size(max = 100, message = "项目标题不能超过100个字符")
    private String title;

    @Size(max = 500, message = "项目摘要不能超过500个字符")
    private String description;

    private String contentHtml;

    @Size(max = 255, message = "封面图不能超过255个字符")
    private String coverImage;

    private Integer campaignType;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startAt;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endAt;

    @DecimalMin(value = "0.00", message = "目标金额不能小于0")
    private BigDecimal targetAmount;

    private Integer status;
}
