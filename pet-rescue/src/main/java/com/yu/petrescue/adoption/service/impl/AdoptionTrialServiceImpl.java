package com.yu.petrescue.adoption.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.adoption.entity.AdoptionTrialEntity;
import com.yu.petrescue.adoption.mapper.AdoptionTrialMapper;
import com.yu.petrescue.adoption.service.AdoptionTrialService;
import org.springframework.stereotype.Service;

/**
 * AdoptionTrial 服务实现。
 */
@Service
public class AdoptionTrialServiceImpl extends ServiceImpl<AdoptionTrialMapper, AdoptionTrialEntity> implements AdoptionTrialService {
}