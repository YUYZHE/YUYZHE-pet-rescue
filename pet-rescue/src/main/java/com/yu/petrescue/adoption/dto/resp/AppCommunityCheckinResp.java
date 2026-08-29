package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * App动态页公开回访响应。
 */
@Data
public class AppCommunityCheckinResp {

    private Long id;

    private Long applicationId;

    private Long userId;

    private String username;

    private Long animalId;

    private String animalName;

    private String animalCoverUrl;

    private Long organizationId;

    private String contentText;

    private List<String> photoUrls;

    private List<String> videoUrls;

    private Integer rating;

    private LocalDateTime checkAt;
}
