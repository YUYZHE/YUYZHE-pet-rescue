package com.yu.petrescue.donation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.donation.entity.DonationRecordEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 捐赠流水记录 Mapper 接口
 */
@Mapper
public interface DonationRecordMapper extends BaseMapper<DonationRecordEntity> {
}
