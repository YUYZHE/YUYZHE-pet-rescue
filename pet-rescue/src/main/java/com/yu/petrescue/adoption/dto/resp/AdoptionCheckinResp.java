package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 领养回访打卡响应对象
 */
@Data
public class AdoptionCheckinResp {

    /**
     * 回访主键
     */
    private Long id;

    /**
     * 申请ID（逻辑关联 pr_adoption_application.id）
     */
    private Long applicationId;

    /**
     * 打卡时间
     */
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

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

}
