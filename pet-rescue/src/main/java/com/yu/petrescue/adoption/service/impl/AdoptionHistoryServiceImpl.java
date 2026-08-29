package com.yu.petrescue.adoption.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.adoption.entity.AdoptionHistoryEntity;
import com.yu.petrescue.adoption.mapper.AdoptionHistoryMapper;
import com.yu.petrescue.adoption.service.AdoptionHistoryService;
import org.springframework.stereotype.Service;

/**
 * AdoptionHistory 服务实现。
 */
@Service
public class AdoptionHistoryServiceImpl extends ServiceImpl<AdoptionHistoryMapper, AdoptionHistoryEntity> implements AdoptionHistoryService {
}