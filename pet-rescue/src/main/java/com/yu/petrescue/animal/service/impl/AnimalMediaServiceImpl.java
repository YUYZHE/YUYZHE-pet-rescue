package com.yu.petrescue.animal.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.animal.entity.AnimalMediaEntity;
import com.yu.petrescue.animal.mapper.AnimalMediaMapper;
import com.yu.petrescue.animal.service.AnimalMediaService;
import org.springframework.stereotype.Service;

/**
 * AnimalMedia 服务实现。
 */
@Service
public class AnimalMediaServiceImpl extends ServiceImpl<AnimalMediaMapper, AnimalMediaEntity> implements AnimalMediaService {
}