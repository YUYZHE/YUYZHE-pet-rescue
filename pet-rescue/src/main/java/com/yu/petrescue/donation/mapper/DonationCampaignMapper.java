package com.yu.petrescue.donation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.donation.entity.DonationCampaignEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 捐赠项目 Mapper 接口
 */
@Mapper
public interface DonationCampaignMapper extends BaseMapper<DonationCampaignEntity> {
}
