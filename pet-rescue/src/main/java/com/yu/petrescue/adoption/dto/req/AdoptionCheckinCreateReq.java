package com.yu.petrescue.adoption.dto.req;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养回访打卡创建请求
 */
@Data
public class AdoptionCheckinCreateReq {

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    @NotNull
    private Long applicationId;

    /**
     * 打卡时间
     */
    @NotNull
    private LocalDateTime checkAt;

    /**
     * 文本内容
     */
    private String contentText;

    /**
     * 照片URL
     */
    private String photoUrl;

    /**
     * 视频URL
     */
    private String videoUrl;

    /**
     * 评分(1~5)
     */
    private Integer rating;

    /**
     * 备注
     */
    private String remark;

}
