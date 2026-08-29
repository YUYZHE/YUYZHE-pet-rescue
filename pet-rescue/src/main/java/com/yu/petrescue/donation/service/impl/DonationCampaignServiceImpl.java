package com.yu.petrescue.donation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.common.service.MinioStorageService;
import com.yu.petrescue.donation.dto.req.AppDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.AppDonationCreateReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignPageReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignSaveReq;
import com.yu.petrescue.donation.dto.req.OrgDonationCampaignStatusReq;
import com.yu.petrescue.donation.dto.req.OrgDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.AppDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.dto.resp.OrgDonationCampaignResp;
import com.yu.petrescue.donation.dto.resp.OrgDonationRecordResp;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import com.yu.petrescue.donation.enums.DonationErrorCodeConstants;
import com.yu.petrescue.donation.mapper.DonationCampaignMapper;
import com.yu.petrescue.donation.mapper.DonationRecordMapper;
import com.yu.petrescue.donation.service.DonationCampaignService;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import com.yu.petrescue.user.entity.UserEntity;
import com.yu.petrescue.user.mapper.UserMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import static com.yu.petrescue.common.exception.util.ServiceExceptionUtil.exception;

/**
 * 捐赠项目服务实现。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DonationCampaignServiceImpl extends ServiceImpl<DonationCampaignMapper, DonationCampaignEntity>
        implements DonationCampaignService {

    private static final int STATUS_ONGOING = 0;
    private static final int STATUS_COMPLETED = 1;
    private static final int STATUS_CLOSED = 2;
    private static final int RECORD_STATUS_PAID = 1;
    private static final int TYPE_DAILY = 0;
    private static final int TYPE_MEDICAL = 1;
    private static final int TYPE_SUPPLY = 2;

    private final DonationRecordMapper donationRecordMapper;
    private final OrganizationMapper organizationMapper;
    private final OrganizationAdminService organizationAdminService;
    private final MinioStorageService minioStorageService;
    private final UserMapper userMapper;

    @Override
    public IPage<AppDonationCampaignResp> appPage(Long userId, AppDonationCampaignPageReq req) {
        LambdaQueryWrapper<DonationCampaignEntity> wrapper = new LambdaQueryWrapper<DonationCampaignEntity>()
                .ne(DonationCampaignEntity::getStatus, STATUS_CLOSED)
                .orderByAsc(DonationCampaignEntity::getEndAt)
                .orderByDesc(DonationCampaignEntity::getId);
        if (req.getCampaignType() != null) {
            wrapper.eq(DonationCampaignEntity::getCampaignType, req.getCampaignType());
        }
        if (StringUtils.hasText(req.getKeyword())) {
            String keyword = req.getKeyword().trim();
            wrapper.and(item -> item.like(DonationCampaignEntity::getTitle, keyword)
                    .or()
                    .like(DonationCampaignEntity::getDescription, keyword));
        }
        IPage<DonationCampaignEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        return toAppPage(page);
    }

    @Override
    public AppDonationCampaignResp appDetail(Long userId, Long campaignId) {
        DonationCampaignEntity campaign = getById(campaignId);
        if (campaign == null || Objects.equals(campaign.getStatus(), STATUS_CLOSED)) {
            throw exception(DonationErrorCodeConstants.DONATION_CAMPAIGN_NOT_FOUND);
        }
        return toAppResp(campaign, loadOrganizationMap(Set.of(campaign.getOrganizationId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AppDonationRecordResp appDonate(Long userId, Long campaignId, AppDonationCreateReq req) {
        DonationCampaignEntity campaign = getById(campaignId);
        if (campaign == null) {
            throw exception(DonationErrorCodeConstants.DONATION_CAMPAIGN_NOT_FOUND);
        }
        if (!isDonatable(campaign)) {
            throw exception(DonationErrorCodeConstants.DONATION_CAMPAIGN_NOT_DONATABLE);
        }
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw exception(DonationErrorCodeConstants.DONATION_AMOUNT_INVALID);
        }

        LocalDateTime now = LocalDateTime.now();
        DonationRecordEntity record = new DonationRecordEntity();
        record.setCampaignId(campaignId);
        record.setUserId(userId);
        record.setAmount(req.getAmount());
        record.setPaymentMethod(StringUtils.hasText(req.getPaymentMethod()) ? req.getPaymentMethod().trim() : "MOCK");
        record.setTransactionId("MOCK_" + now.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        record.setStatus(RECORD_STATUS_PAID);
        record.setDonateAt(now);
        record.setPaidAt(now);
        record.setAnonymous(Boolean.TRUE.equals(req.getAnonymous()) ? 1 : 0);
        record.setRemark(StringUtils.hasText(req.getRemark()) ? req.getRemark().trim() : null);
        donationRecordMapper.insert(record);

        campaign.setRaisedAmount(nullToZero(campaign.getRaisedAmount()).add(req.getAmount()));
        if (campaign.getTargetAmount() != null && campaign.getTargetAmount().compareTo(BigDecimal.ZERO) > 0
                && campaign.getRaisedAmount().compareTo(campaign.getTargetAmount()) >= 0) {
            campaign.setStatus(STATUS_COMPLETED);
        }
        updateById(campaign);
        log.info("用户模拟捐赠完成，userId={}，campaignId={}，recordId={}，amount={}",
                userId, campaignId, record.getId(), req.getAmount());

        AppDonationRecordResp resp = new AppDonationRecordResp();
        resp.setId(record.getId());
        resp.setCampaignId(record.getCampaignId());
        resp.setCampaignTitle(campaign.getTitle());
        resp.setAmount(record.getAmount());
        resp.setPaymentMethod(record.getPaymentMethod());
        resp.setTransactionId(record.getTransactionId());
        resp.setStatus(record.getStatus());
        resp.setStatusText(recordStatusText(record.getStatus()));
        resp.setDonateAt(record.getDonateAt());
        resp.setPaidAt(record.getPaidAt());
        resp.setRemark(record.getRemark());
        return resp;
    }

    @Override
    public IPage<OrgDonationCampaignResp> orgPage(Long operatorId, OrgDonationCampaignPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        LambdaQueryWrapper<DonationCampaignEntity> wrapper = new LambdaQueryWrapper<DonationCampaignEntity>()
                .eq(DonationCampaignEntity::getOrganizationId, req.getOrganizationId())
                .orderByDesc(DonationCampaignEntity::getCreatedAt)
                .orderByDesc(DonationCampaignEntity::getId);
        if (req.getStatus() != null) {
            wrapper.eq(DonationCampaignEntity::getStatus, req.getStatus());
        }
        if (req.getCampaignType() != null) {
            wrapper.eq(DonationCampaignEntity::getCampaignType, req.getCampaignType());
        }
        if (StringUtils.hasText(req.getKeyword())) {
            String keyword = req.getKeyword().trim();
            wrapper.and(item -> item.like(DonationCampaignEntity::getTitle, keyword)
                    .or()
                    .like(DonationCampaignEntity::getDescription, keyword));
        }
        IPage<DonationCampaignEntity> page = page(Page.of(req.getPageNo(), req.getPageSize()), wrapper);
        return toOrgPage(page);
    }

    @Override
    public OrgDonationCampaignResp orgDetail(Long operatorId, Long campaignId, Long organizationId) {
        checkOrganizationAccess(operatorId, organizationId);
        return toOrgResp(getOrgCampaign(campaignId, organizationId), loadRecordCountMap(Set.of(campaignId)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgDonationCampaignResp orgCreate(Long operatorId, OrgDonationCampaignSaveReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateSaveReq(req);
        DonationCampaignEntity campaign = new DonationCampaignEntity();
        fillCampaign(campaign, req);
        campaign.setRaisedAmount(BigDecimal.ZERO);
        campaign.setStatus(req.getStatus() == null ? STATUS_ONGOING : req.getStatus());
        save(campaign);
        log.info("机构创建捐赠项目，operatorId={}，organizationId={}，campaignId={}",
                operatorId, req.getOrganizationId(), campaign.getId());
        return toOrgResp(campaign, Collections.emptyMap());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgDonationCampaignResp orgUpdate(Long operatorId, Long campaignId, OrgDonationCampaignSaveReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateSaveReq(req);
        DonationCampaignEntity campaign = getOrgCampaign(campaignId, req.getOrganizationId());
        fillCampaign(campaign, req);
        if (req.getStatus() != null) {
            validateStatus(req.getStatus());
            campaign.setStatus(req.getStatus());
        }
        updateById(campaign);
        log.info("机构更新捐赠项目，operatorId={}，organizationId={}，campaignId={}",
                operatorId, req.getOrganizationId(), campaignId);
        return toOrgResp(getById(campaignId), loadRecordCountMap(Set.of(campaignId)));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgDonationCampaignResp orgUpdateStatus(Long operatorId, Long campaignId, OrgDonationCampaignStatusReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        validateStatus(req.getStatus());
        DonationCampaignEntity campaign = getOrgCampaign(campaignId, req.getOrganizationId());
        campaign.setStatus(req.getStatus());
        updateById(campaign);
        log.info("机构更新捐赠项目状态，operatorId={}，organizationId={}，campaignId={}，status={}",
                operatorId, req.getOrganizationId(), campaignId, req.getStatus());
        return toOrgResp(getById(campaignId), loadRecordCountMap(Set.of(campaignId)));
    }

    @Override
    public IPage<OrgDonationRecordResp> orgRecordPage(Long operatorId, Long campaignId, OrgDonationRecordPageReq req) {
        checkOrganizationAccess(operatorId, req.getOrganizationId());
        DonationCampaignEntity campaign = getOrgCampaign(campaignId, req.getOrganizationId());
        IPage<DonationRecordEntity> page = donationRecordMapper.selectPage(Page.of(req.getPageNo(), req.getPageSize()),
                new LambdaQueryWrapper<DonationRecordEntity>()
                        .eq(DonationRecordEntity::getCampaignId, campaignId)
                        .orderByDesc(DonationRecordEntity::getDonateAt)
                        .orderByDesc(DonationRecordEntity::getId));
        Page<OrgDonationRecordResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Map<Long, UserEntity> userMap = loadUserMap(page.getRecords());
        result.setRecords(page.getRecords().stream()
                .map(record -> toOrgRecordResp(record, campaign, userMap.get(record.getUserId())))
                .toList());
        return result;
    }

    private IPage<AppDonationCampaignResp> toAppPage(IPage<DonationCampaignEntity> page) {
        Page<AppDonationCampaignResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Set<Long> organizationIds = page.getRecords().stream()
                .map(DonationCampaignEntity::getOrganizationId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, OrganizationEntity> organizationMap = loadOrganizationMap(organizationIds);
        result.setRecords(page.getRecords().stream().map(item -> toAppResp(item, organizationMap)).toList());
        return result;
    }

    private IPage<OrgDonationCampaignResp> toOrgPage(IPage<DonationCampaignEntity> page) {
        Page<OrgDonationCampaignResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }
        Set<Long> campaignIds = page.getRecords().stream().map(DonationCampaignEntity::getId).collect(Collectors.toSet());
        Map<Long, Long> countMap = loadRecordCountMap(campaignIds);
        result.setRecords(page.getRecords().stream().map(item -> toOrgResp(item, countMap)).toList());
        return result;
    }

    private AppDonationCampaignResp toAppResp(DonationCampaignEntity campaign, Map<Long, OrganizationEntity> organizationMap) {
        AppDonationCampaignResp resp = new AppDonationCampaignResp();
        resp.setId(campaign.getId());
        resp.setOrganizationId(campaign.getOrganizationId());
        OrganizationEntity organization = organizationMap.get(campaign.getOrganizationId());
        resp.setOrganizationName(organization == null ? "救助机构" : organization.getName());
        resp.setTitle(campaign.getTitle());
        resp.setDescription(campaign.getDescription());
        resp.setContentHtml(campaign.getContentHtml());
        resp.setCoverImage(resolveObjectUrl(campaign.getCoverImage()));
        resp.setCampaignType(campaign.getCampaignType());
        resp.setCampaignTypeText(typeText(campaign.getCampaignType()));
        resp.setStartAt(campaign.getStartAt());
        resp.setEndAt(campaign.getEndAt());
        resp.setTargetAmount(nullToZero(campaign.getTargetAmount()));
        resp.setRaisedAmount(nullToZero(campaign.getRaisedAmount()));
        resp.setStatus(campaign.getStatus());
        resp.setStatusText(statusText(campaign.getStatus()));
        resp.setDonatable(isDonatable(campaign));
        return resp;
    }

    private OrgDonationCampaignResp toOrgResp(DonationCampaignEntity campaign, Map<Long, Long> recordCountMap) {
        OrgDonationCampaignResp resp = new OrgDonationCampaignResp();
        resp.setId(campaign.getId());
        resp.setOrganizationId(campaign.getOrganizationId());
        resp.setTitle(campaign.getTitle());
        resp.setDescription(campaign.getDescription());
        resp.setContentHtml(campaign.getContentHtml());
        resp.setCoverImage(resolveObjectUrl(campaign.getCoverImage()));
        resp.setCoverImageObjectName(campaign.getCoverImage());
        resp.setCampaignType(campaign.getCampaignType());
        resp.setCampaignTypeText(typeText(campaign.getCampaignType()));
        resp.setStartAt(campaign.getStartAt());
        resp.setEndAt(campaign.getEndAt());
        resp.setTargetAmount(nullToZero(campaign.getTargetAmount()));
        resp.setRaisedAmount(nullToZero(campaign.getRaisedAmount()));
        resp.setStatus(campaign.getStatus());
        resp.setStatusText(statusText(campaign.getStatus()));
        resp.setRecordCount(recordCountMap.getOrDefault(campaign.getId(), 0L));
        resp.setCreatedAt(campaign.getCreatedAt());
        resp.setUpdatedAt(campaign.getUpdatedAt());
        return resp;
    }

    private OrgDonationRecordResp toOrgRecordResp(DonationRecordEntity record, DonationCampaignEntity campaign, UserEntity user) {
        OrgDonationRecordResp resp = new OrgDonationRecordResp();
        resp.setId(record.getId());
        resp.setCampaignId(record.getCampaignId());
        resp.setCampaignTitle(campaign.getTitle());
        resp.setUserId(record.getUserId());
        resp.setUsername(user == null ? "用户 #" + record.getUserId() : user.getUsername());
        resp.setAmount(record.getAmount());
        resp.setPaymentMethod(record.getPaymentMethod());
        resp.setTransactionId(record.getTransactionId());
        resp.setStatus(record.getStatus());
        resp.setStatusText(recordStatusText(record.getStatus()));
        resp.setDonateAt(record.getDonateAt());
        resp.setPaidAt(record.getPaidAt());
        resp.setAnonymous(record.getAnonymous());
        resp.setRemark(record.getRemark());
        return resp;
    }

    private Map<Long, OrganizationEntity> loadOrganizationMap(Set<Long> organizationIds) {
        if (CollectionUtils.isEmpty(organizationIds)) {
            return Collections.emptyMap();
        }
        return organizationMapper.selectList(new LambdaQueryWrapper<OrganizationEntity>().in(OrganizationEntity::getId, organizationIds))
                .stream()
                .collect(Collectors.toMap(OrganizationEntity::getId, Function.identity(), (left, right) -> left));
    }

    private Map<Long, Long> loadRecordCountMap(Set<Long> campaignIds) {
        if (CollectionUtils.isEmpty(campaignIds)) {
            return Collections.emptyMap();
        }
        return donationRecordMapper.selectList(new LambdaQueryWrapper<DonationRecordEntity>()
                        .in(DonationRecordEntity::getCampaignId, campaignIds))
                .stream()
                .collect(Collectors.groupingBy(DonationRecordEntity::getCampaignId, Collectors.counting()));
    }

    private Map<Long, UserEntity> loadUserMap(List<DonationRecordEntity> records) {
        if (userMapper == null || CollectionUtils.isEmpty(records)) {
            return Collections.emptyMap();
        }
        Set<Long> userIds = records.stream().map(DonationRecordEntity::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return userMapper.selectList(new LambdaQueryWrapper<UserEntity>().in(UserEntity::getId, userIds))
                .stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity(), (left, right) -> left));
    }

    private DonationCampaignEntity getOrgCampaign(Long campaignId, Long organizationId) {
        DonationCampaignEntity campaign = getById(campaignId);
        if (campaign == null || !Objects.equals(campaign.getOrganizationId(), organizationId)) {
            throw exception(DonationErrorCodeConstants.DONATION_CAMPAIGN_NOT_FOUND);
        }
        return campaign;
    }

    private void checkOrganizationAccess(Long operatorId, Long organizationId) {
        if (organizationId == null || organizationId <= 0) {
            throw exception(DonationErrorCodeConstants.DONATION_ORGANIZATION_ID_INVALID);
        }
        if (!organizationAdminService.canManage(operatorId, organizationId)) {
            throw exception(DonationErrorCodeConstants.DONATION_ORGANIZATION_FORBIDDEN);
        }
    }

    private void fillCampaign(DonationCampaignEntity campaign, OrgDonationCampaignSaveReq req) {
        campaign.setOrganizationId(req.getOrganizationId());
        campaign.setTitle(req.getTitle().trim());
        campaign.setDescription(StringUtils.hasText(req.getDescription()) ? req.getDescription().trim() : null);
        campaign.setContentHtml(StringUtils.hasText(req.getContentHtml()) ? req.getContentHtml().trim() : null);
        campaign.setCoverImage(StringUtils.hasText(req.getCoverImage()) ? req.getCoverImage().trim() : null);
        campaign.setCampaignType(req.getCampaignType() == null ? TYPE_DAILY : req.getCampaignType());
        campaign.setStartAt(req.getStartAt());
        campaign.setEndAt(req.getEndAt());
        campaign.setTargetAmount(req.getTargetAmount() == null ? BigDecimal.ZERO : req.getTargetAmount().max(BigDecimal.ZERO));
    }

    private void validateSaveReq(OrgDonationCampaignSaveReq req) {
        if (req.getEndAt().isBefore(req.getStartAt())) {
            throw exception(DonationErrorCodeConstants.DONATION_CAMPAIGN_NOT_DONATABLE);
        }
        if (req.getStatus() != null) {
            validateStatus(req.getStatus());
        }
        if (req.getCampaignType() != null && (req.getCampaignType() < TYPE_DAILY || req.getCampaignType() > TYPE_SUPPLY)) {
            throw exception(DonationErrorCodeConstants.DONATION_TYPE_INVALID);
        }
    }

    private void validateStatus(Integer status) {
        if (status == null || status < STATUS_ONGOING || status > STATUS_CLOSED) {
            throw exception(DonationErrorCodeConstants.DONATION_STATUS_INVALID);
        }
    }

    private boolean isDonatable(DonationCampaignEntity campaign) {
        return Objects.equals(campaign.getStatus(), STATUS_ONGOING)
                && campaign.getEndAt() != null
                && campaign.getEndAt().isAfter(LocalDateTime.now());
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String typeText(Integer type) {
        if (type == null) {
            return "日常救助";
        }
        return switch (type) {
            case TYPE_DAILY -> "日常救助";
            case TYPE_MEDICAL -> "医疗救助";
            case TYPE_SUPPLY -> "物资救助";
            default -> "未知";
        };
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case STATUS_ONGOING -> "进行中";
            case STATUS_COMPLETED -> "已完成";
            case STATUS_CLOSED -> "已关闭";
            default -> "未知";
        };
    }

    private String recordStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case 0 -> "待支付";
            case RECORD_STATUS_PAID -> "已完成";
            case 2 -> "已取消";
            default -> "未知";
        };
    }

    private String resolveObjectUrl(String objectNameOrUrl) {
        if (!StringUtils.hasText(objectNameOrUrl)) {
            return null;
        }
        String value = objectNameOrUrl.trim();
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            return value;
        }
        if (minioStorageService == null) {
            return value;
        }
        try {
            return minioStorageService.getPresignedUrl(value, 24);
        } catch (RuntimeException ex) {
            log.warn("捐赠项目封面预览地址生成失败，objectName={}", value);
            return null;
        }
    }
}
