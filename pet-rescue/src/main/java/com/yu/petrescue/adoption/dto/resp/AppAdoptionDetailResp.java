package com.yu.petrescue.adoption.dto.resp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Current user's adoption detail with workflow history.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppAdoptionDetailResp extends AppAdoptionRecordResp {

    private Trial trial;

    private Agreement agreement;

    private List<Checkin> checkinList = new ArrayList<>();

    private List<History> historyList = new ArrayList<>();

    @Data
    public static class Trial {

        private Long id;

        private LocalDateTime startAt;

        private LocalDateTime endAt;

        private Integer status;

        private String statusText;

        private String evaluation;
    }

    @Data
    public static class Agreement {

        private Long id;

        private Integer agreementType;

        private String agreementTypeText;

        private String fileUrl;

        private Integer signStatus;

        private String signStatusText;

        private LocalDateTime signedAt;
    }

    @Data
    public static class Checkin {

        private Long id;

        private LocalDateTime checkAt;

        private String contentText;

        private String photoUrl;

        private List<String> photoUrls = new ArrayList<>();

        private String videoUrl;

        private List<String> videoUrls = new ArrayList<>();

        private Integer rating;

        private String remark;
    }

    @Data
    public static class History {

        private Long id;

        private Integer fromStatus;

        private Integer toStatus;

        private String toStatusText;

        private String operationNote;

        private LocalDateTime operationAt;
    }
}
