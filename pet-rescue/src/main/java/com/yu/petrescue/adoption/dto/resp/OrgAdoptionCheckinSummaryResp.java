package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 机构端回访聚合响应。
 * <p>
 * 按领养申请聚合，主列表只展示最近一次回访摘要，完整回访记录由详情接口查看。
 */
@Data
public class OrgAdoptionCheckinSummaryResp {

    private Long applicationId;

    private Long organizationId;

    private Long userId;

    private String applicantName;

    private String applicantPhone;

    private Long animalId;

    private String animalName;

    private String animalCoverUrl;

    private Integer currentStatus;

    private String currentStatusText;

    private Integer checkinCount;

    private Long latestCheckinId;

    private LocalDateTime latestCheckAt;

    private String latestContentText;

    private Integer latestPhotoCount;

    private Integer latestVideoCount;

    private Integer latestRating;

    private String latestRemark;
}
