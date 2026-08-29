package com.yu.petrescue.organization.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yu.petrescue.organization.entity.OrganizationEntity;
import com.yu.petrescue.organization.mapper.OrganizationMapper;
import com.yu.petrescue.organization.service.OrganizationService;
import org.springframework.stereotype.Service;

/**
 * Organization 服务实现。
 */
@Service
public class OrganizationServiceImpl extends ServiceImpl<OrganizationMapper, OrganizationEntity> implements OrganizationService {
}