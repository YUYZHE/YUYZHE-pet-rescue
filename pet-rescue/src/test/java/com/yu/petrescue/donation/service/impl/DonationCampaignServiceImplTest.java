package com.yu.petrescue.donation.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yu.petrescue.donation.dto.req.AppDonationCreateReq;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import com.yu.petrescue.donation.mapper.DonationCampaignMapper;
import com.yu.petrescue.donation.mapper.DonationRecordMapper;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.organization.service.OrganizationAdminService;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DonationCampaignServiceImplTest {

    @Mock
    private DonationCampaignMapper campaignMapper;

    @Mock
    private DonationRecordMapper recordMapper;

    @Mock
    private OrganizationMapper organizationMapper;

    @Mock
    private OrganizationAdminService organizationAdminService;

    private DonationCampaignServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DonationCampaignServiceImpl(recordMapper, organizationMapper, organizationAdminService, null, null);
        ReflectionTestUtils.setField(service, "baseMapper", campaignMapper);
    }

    @Test
    void appDonateCreatesCompletedRecordAndIncrementsRaisedAmount() {
        DonationCampaignEntity campaign = new DonationCampaignEntity();
        campaign.setId(10L);
        campaign.setOrganizationId(20L);
        campaign.setTitle("医疗救助");
        campaign.setStatus(0);
        campaign.setStartAt(LocalDateTime.now().minusDays(1));
        campaign.setEndAt(LocalDateTime.now().plusDays(1));
        campaign.setRaisedAmount(new BigDecimal("20.00"));
        when(campaignMapper.selectById(10L)).thenReturn(campaign);

        AppDonationCreateReq req = new AppDonationCreateReq();
        req.setAmount(new BigDecimal("30.50"));
        req.setPaymentMethod("MOCK");
        req.setRemark("加油");

        service.appDonate(99L, 10L, req);

        ArgumentCaptor<DonationRecordEntity> recordCaptor = ArgumentCaptor.forClass(DonationRecordEntity.class);
        verify(recordMapper).insert(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getCampaignId()).isEqualTo(10L);
        assertThat(recordCaptor.getValue().getUserId()).isEqualTo(99L);
        assertThat(recordCaptor.getValue().getAmount()).isEqualByComparingTo("30.50");
        assertThat(recordCaptor.getValue().getStatus()).isEqualTo(1);
        assertThat(recordCaptor.getValue().getTransactionId()).startsWith("MOCK_");

        ArgumentCaptor<DonationCampaignEntity> campaignCaptor = ArgumentCaptor.forClass(DonationCampaignEntity.class);
        verify(campaignMapper).updateById(campaignCaptor.capture());
        assertThat(campaignCaptor.getValue().getRaisedAmount()).isEqualByComparingTo("50.50");
    }
}
