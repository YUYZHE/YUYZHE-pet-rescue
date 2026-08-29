package com.yu.petrescue.donation.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.donation.dto.req.AppDonationRecordPageReq;
import com.yu.petrescue.donation.dto.resp.AppDonationRecordResp;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import com.yu.petrescue.donation.mapper.DonationRecordMapper;
import com.yu.petrescue.donation.service.DonationCampaignService;
import com.yu.petrescue.donation.service.DonationRecordService;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

/**
 * 捐赠流水记录服务实现类
 */
@Service
@RequiredArgsConstructor
public class DonationRecordServiceImpl extends ServiceImpl<DonationRecordMapper, DonationRecordEntity> implements DonationRecordService {

    private final DonationCampaignService donationCampaignService;

    @Override
    public IPage<AppDonationRecordResp> pageCurrentUserDonations(Long userId, AppDonationRecordPageReq req) {
        IPage<DonationRecordEntity> page = this.lambdaQuery()
                .eq(DonationRecordEntity::getUserId, userId)
                .orderByDesc(DonationRecordEntity::getDonateAt)
                .page(Page.of(req.getPageNo(), req.getPageSize()));

        Page<AppDonationRecordResp> result = Page.of(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollectionUtils.isEmpty(page.getRecords())) {
            result.setRecords(Collections.emptyList());
            return result;
        }

        Set<Long> campaignIds = page.getRecords().stream()
                .map(DonationRecordEntity::getCampaignId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, DonationCampaignEntity> campaignMap = CollectionUtils.isEmpty(campaignIds)
                ? Collections.emptyMap()
                : donationCampaignService.lambdaQuery()
                .in(DonationCampaignEntity::getId, campaignIds)
                .list()
                .stream()
                .collect(Collectors.toMap(DonationCampaignEntity::getId, Function.identity()));

        result.setRecords(page.getRecords().stream()
                .map(record -> toAppResp(record, campaignMap))
                .toList());
        return result;
    }

    private AppDonationRecordResp toAppResp(DonationRecordEntity record,
                                            Map<Long, DonationCampaignEntity> campaignMap) {
        AppDonationRecordResp resp = new AppDonationRecordResp();
        resp.setId(record.getId());
        resp.setCampaignId(record.getCampaignId());
        DonationCampaignEntity campaign = campaignMap.get(record.getCampaignId());
        resp.setCampaignTitle(campaign == null ? "公益捐赠项目" : campaign.getTitle());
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

    private String recordStatusText(Integer status) {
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
}
