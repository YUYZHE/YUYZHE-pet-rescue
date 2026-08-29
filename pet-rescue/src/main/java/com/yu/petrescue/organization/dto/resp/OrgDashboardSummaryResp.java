package com.yu.petrescue.organization.dto.resp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 机构端工作台汇总响应。
 */
@Data
public class OrgDashboardSummaryResp {

    private Metrics metrics;

    private List<TodoItem> todoList;

    private List<TrendItem> adoptionTrend;

    private List<DistributionItem> animalStatusDistribution;

    private List<DistributionItem> adoptionFunnel;

    private List<RecentItem> recentAdoptions;

    private List<RecentItem> recentChats;

    private List<RecentItem> recentCheckins;

    @Data
    public static class Metrics {

        private Long totalAnimals;

        private Long publishedAnimals;

        private Long pendingAdoptions;

        private Long monthApprovedAdoptions;

        private Long activeChats;

        private Long pendingChats;

        private Long pendingCheckins;

        private Long pendingVolunteerApplications;

        private Long activeVolunteers;

        private Long activeEvents;

        private Long pendingEventParticipants;

        private BigDecimal adoptionRate;
    }

    @Data
    public static class TodoItem {

        private String key;

        private String title;

        private String description;

        private Long count;

        private String routePath;

        private String level;
    }

    @Data
    public static class TrendItem {

        private LocalDate date;

        private Long adoptions;

        private Long newAnimals;
    }

    @Data
    public static class DistributionItem {

        private Integer code;

        private String label;

        private Long value;
    }

    @Data
    public static class RecentItem {

        private Long id;

        private String title;

        private String subtitle;

        private String statusText;

        private LocalDateTime time;

        private String routePath;
    }
}
