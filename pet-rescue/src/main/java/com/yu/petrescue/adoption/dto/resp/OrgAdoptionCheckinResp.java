package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 机构端回访记录响应。
 */
@Data
public class OrgAdoptionCheckinResp {

    private Long id;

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

    private LocalDateTime checkAt;

    private String contentText;

    private List<String> photoUrls;

    private List<String> videoUrls;

    private Integer rating;

    private String remark;
}
