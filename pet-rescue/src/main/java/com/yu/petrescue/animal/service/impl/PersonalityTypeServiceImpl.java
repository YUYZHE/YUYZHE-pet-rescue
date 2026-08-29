package com.yu.petrescue.animal.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.animal.entity.PersonalityTypeEntity;
import com.yu.petrescue.animal.mapper.PersonalityTypeMapper;
import com.yu.petrescue.animal.service.PersonalityTypeService;
import org.springframework.stereotype.Service;

/**
 * PersonalityType 服务实现。
 */
@Service
public class PersonalityTypeServiceImpl extends ServiceImpl<PersonalityTypeMapper, PersonalityTypeEntity> implements PersonalityTypeService {
}