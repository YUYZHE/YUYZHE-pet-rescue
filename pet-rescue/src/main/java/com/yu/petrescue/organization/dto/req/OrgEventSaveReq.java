package com.yu.petrescue.organization.dto.req;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端活动保存请求。
 */
@Data
public class OrgEventSaveReq {

    @NotNull(message = "请选择机构")
    @Positive(message = "机构不正确")
    private Long organizationId;

    @NotBlank(message = "请填写活动标题")
    @Size(max = 100, message = "活动标题不能超过100个字符")
    private String title;

    @Size(max = 500, message = "活动摘要不能超过500个字符")
    private String description;

    /**
     * 活动富文本正文HTML。
     */
    private String contentHtml;

    @Size(max = 255, message = "封面地址不能超过255个字符")
    private String coverImage;

    @Size(max = 100, message = "活动地点不能超过100个字符")
    private String location;

    /**
     * 活动类型：0-普通公益，1-志愿服务，2-领养宣传。
     */
    private Integer eventType;

    @NotNull(message = "请选择开始时间")
    private LocalDateTime startAt;

    @NotNull(message = "请选择结束时间")
    private LocalDateTime endAt;

    private Integer volunteersNeeded;

    private BigDecimal donationGoal;

    private Integer status;
}
