package com.yu.petrescue.common.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yu.petrescue.adoption.entity.AdoptionApplicationEntity;
import com.yu.petrescue.adoption.mapper.AdoptionApplicationMapper;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.animal.mapper.AnimalMapper;
import com.yu.petrescue.common.dto.resp.PlatformDashboardRecentItemResp;
import com.yu.petrescue.common.dto.resp.PlatformDashboardSummaryResp;
import com.yu.petrescue.common.service.PlatformDashboardService;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import com.yu.petrescue.donation.mapper.DonationCampaignMapper;
import com.yu.petrescue.donation.mapper.DonationRecordMapper;
import com.yu.petrescue.organization.entity.EventEntity;
import com.yu.petrescue.organization.entity.OrganizationApplicationEntity;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.mapper.EventMapper;
import com.yu.petrescue.organization.mapper.OrganizationApplicationMapper;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import com.yu.petrescue.volunteer.entity.VolunteerApplicationEntity;
import com.yu.petrescue.volunteer.mapper.VolunteerApplicationMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 平台工作台汇总实现。
 */
@Service
@RequiredArgsConstructor
public class PlatformDashboardServiceImpl implements PlatformDashboardService {

    private static final int RECENT_LIMIT = 5;

    private final UserMapper userMapper;
    private final OrganizationMapper organizationMapper;
    private final OrganizationApplicationMapper organizationApplicationMapper;
    private final AdoptionApplicationMapper adoptionApplicationMapper;
    private final VolunteerApplicationMapper volunteerApplicationMapper;
    private final AnimalMapper animalMapper;
    private final EventMapper eventMapper;
    private final DonationCampaignMapper donationCampaignMapper;
    private final DonationRecordMapper donationRecordMapper;

    @Override
    public PlatformDashboardSummaryResp summary() {
        PlatformDashboardSummaryResp resp = new PlatformDashboardSummaryResp();
        resp.setUserTotal(userMapper.selectCount(null));
        resp.setActiveUserTotal(userMapper.selectCount(Wrappers.lambdaQuery(UserEntity.class)
                .eq(UserEntity::getStatus, 1)));
        resp.setOrganizationTotal(organizationMapper.selectCount(null));
        resp.setActiveOrganizationTotal(organizationMapper.selectCount(Wrappers.lambdaQuery(OrganizationEntity.class)
                .eq(OrganizationEntity::getStatus, 1)));
        resp.setPendingOrganizationApplicationTotal(organizationApplicationMapper.selectCount(
                Wrappers.lambdaQuery(OrganizationApplicationEntity.class).eq(OrganizationApplicationEntity::getStatus, 0)));
        resp.setPendingAdoptionApplicationTotal(adoptionApplicationMapper.selectCount(
                Wrappers.lambdaQuery(AdoptionApplicationEntity.class).eq(AdoptionApplicationEntity::getCurrentStatus, 0)));
        resp.setPendingVolunteerApplicationTotal(volunteerApplicationMapper.selectCount(
                Wrappers.lambdaQuery(VolunteerApplicationEntity.class).eq(VolunteerApplicationEntity::getStatus, 0)));
        resp.setAnimalTotal(animalMapper.selectCount(null));
        resp.setAvailableAnimalTotal(animalMapper.selectCount(Wrappers.lambdaQuery(AnimalEntity.class)
                .eq(AnimalEntity::getStatus, 1)));
        resp.setEventTotal(eventMapper.selectCount(null));
        resp.setDonationCampaignTotal(donationCampaignMapper.selectCount(null));
        resp.setDonationAmountTotal(sumPaidDonationAmount());
        resp.setRecentOrganizationApplications(recentOrganizationApplications());
        resp.setRecentAdoptionApplications(recentAdoptionApplications());
        resp.setRecentDonationRecords(recentDonationRecords());
        resp.setRecentEvents(recentEvents());
        return resp;
    }

    private BigDecimal sumPaidDonationAmount() {
        return donationRecordMapper.selectList(Wrappers.lambdaQuery(DonationRecordEntity.class)
                        .eq(DonationRecordEntity::getStatus, 1))
                .stream()
                .map(DonationRecordEntity::getAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<PlatformDashboardRecentItemResp> recentOrganizationApplications() {
        return organizationApplicationMapper.selectList(Wrappers.lambdaQuery(OrganizationApplicationEntity.class)
                        .orderByDesc(OrganizationApplicationEntity::getCreatedAt)
                        .last("LIMIT " + RECENT_LIMIT))
                .stream()
                .map(item -> recentItem(item.getId(), "organization_application", item.getOrganizationName(),
                        item.getContactName(), item.getStatus(), organizationApplicationStatusText(item.getStatus()),
                        null, item.getCreatedAt(), "/organization-applications"))
                .toList();
    }

    private List<PlatformDashboardRecentItemResp> recentAdoptionApplications() {
        return adoptionApplicationMapper.selectList(Wrappers.lambdaQuery(AdoptionApplicationEntity.class)
                        .orderByDesc(AdoptionApplicationEntity::getApplyAt)
                        .last("LIMIT " + RECENT_LIMIT))
                .stream()
                .map(item -> recentItem(item.getId(), "adoption_application", "领养申请 #" + item.getId(),
                        "动物ID：" + item.getAnimalId() + " / 用户ID：" + item.getUserId(),
                        item.getCurrentStatus(), adoptionStatusText(item.getCurrentStatus()),
                        null, item.getApplyAt(), "/dashboard"))
                .toList();
    }

    private List<PlatformDashboardRecentItemResp> recentDonationRecords() {
        return donationRecordMapper.selectList(Wrappers.lambdaQuery(DonationRecordEntity.class)
                        .orderByDesc(DonationRecordEntity::getDonateAt)
                        .last("LIMIT " + RECENT_LIMIT))
                .stream()
                .map(item -> recentItem(item.getId(), "donation_record", "捐赠记录 #" + item.getId(),
                        "项目ID：" + item.getCampaignId() + " / 用户ID：" + item.getUserId(),
                        item.getStatus(), donationRecordStatusText(item.getStatus()),
                        item.getAmount(), item.getDonateAt(), "/dashboard"))
                .toList();
    }

    private List<PlatformDashboardRecentItemResp> recentEvents() {
        return eventMapper.selectList(Wrappers.lambdaQuery(EventEntity.class)
                        .orderByDesc(EventEntity::getCreatedAt)
                        .last("LIMIT " + RECENT_LIMIT))
                .stream()
                .sorted(Comparator.comparing(EventEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(item -> recentItem(item.getId(), "event", item.getTitle(), item.getLocation(),
                        item.getStatus(), eventStatusText(item.getStatus()),
                        null, item.getCreatedAt(), "/dashboard"))
                .toList();
    }

    private PlatformDashboardRecentItemResp recentItem(Long id, String type, String title, String subtitle,
                                                       Integer status, String statusText, BigDecimal amount,
                                                       LocalDateTime occurredAt, String targetPath) {
        PlatformDashboardRecentItemResp resp = new PlatformDashboardRecentItemResp();
        resp.setId(id);
        resp.setType(type);
        resp.setTitle(title);
        resp.setSubtitle(subtitle);
        resp.setStatus(status);
        resp.setStatusText(statusText);
        resp.setAmount(amount);
        resp.setOccurredAt(occurredAt);
        resp.setTargetPath(targetPath);
        return resp;
    }

    private String organizationApplicationStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已通过";
            case 2 -> "已拒绝";
            default -> "未知";
        };
    }

    private String adoptionStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待审核";
            case 1 -> "已预约";
            case 2 -> "面谈中";
            case 3 -> "试养中";
            case 4 -> "待确认";
            case 5 -> "已通过";
            case 6 -> "已拒绝";
            case 7 -> "已取消";
            default -> "未知";
        };
    }

    private String donationRecordStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待支付";
            case 1 -> "已完成";
            case 2 -> "已取消";
            default -> "未知";
        };
    }

    private String eventStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "未开始";
            case 1 -> "进行中";
            case 2 -> "已结束";
            case 3 -> "已取消";
            default -> "未知";
        };
    }
}
