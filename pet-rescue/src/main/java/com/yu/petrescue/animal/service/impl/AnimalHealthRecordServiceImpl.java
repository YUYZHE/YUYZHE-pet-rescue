package com.yu.petrescue.animal.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.animal.entity.AnimalHealthRecordEntity;
import com.yu.petrescue.animal.mapper.AnimalHealthRecordMapper;
import com.yu.petrescue.animal.service.AnimalHealthRecordService;
import org.springframework.stereotype.Service;

/**
 * AnimalHealthRecord 服务实现。
 */
@Service
public class AnimalHealthRecordServiceImpl extends ServiceImpl<AnimalHealthRecordMapper, AnimalHealthRecordEntity> implements AnimalHealthRecordService {
}