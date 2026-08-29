package com.yu.petrescue.adoption.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yu.petrescue.adoption.entity.AdoptionAgreementEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 领养协议 Mapper 接口
 */
@Mapper
public interface AdoptionAgreementMapper extends BaseMapper<AdoptionAgreementEntity> {
}
