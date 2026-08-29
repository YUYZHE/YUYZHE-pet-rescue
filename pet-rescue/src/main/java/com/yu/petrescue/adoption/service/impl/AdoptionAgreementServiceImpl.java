package com.yu.petrescue.adoption.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.adoption.entity.AdoptionAgreementEntity;
import com.yu.petrescue.adoption.mapper.AdoptionAgreementMapper;
import com.yu.petrescue.adoption.service.AdoptionAgreementService;
import org.springframework.stereotype.Service;

/**
 * AdoptionAgreement 服务实现。
 */
@Service
public class AdoptionAgreementServiceImpl extends ServiceImpl<AdoptionAgreementMapper, AdoptionAgreementEntity> implements AdoptionAgreementService {
}