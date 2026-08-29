package com.yu.petrescue.volunteer.dto.resp;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * Volunteer center data for the current user.
 */
@Data
public class AppVolunteerCenterResp {

    private Boolean isVolunteer;

    private Integer totalHours;

    private List<Membership> memberships;

    private List<Application> applications;

    @Data
    public static class Membership {
        private Long id;
        private Long organizationId;
        private String organizationName;
        private String roleName;
        private Integer status;
        private String statusText;
        private Integer totalHours;
        private LocalDateTime joinedAt;
    }

    @Data
    public static class Application {
        private Long id;
        private Long organizationId;
        private String organizationName;
        private String reason;
        private Integer status;
        private String statusText;
        private LocalDateTime applyAt;
        private LocalDateTime updatedAt;
    }
}
