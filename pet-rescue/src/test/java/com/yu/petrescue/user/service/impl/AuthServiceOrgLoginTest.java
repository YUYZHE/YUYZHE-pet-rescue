package com.yu.petrescue.user.service.impl;

import com.yu.petrescue.user.dto.req.OrgPasswordLoginReq;
import com.yu.petrescue.user.dto.resp.OrgOrganizationResp;
import com.yu.petrescue.user.service.AuthService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthServiceOrgLoginTest {

    @Test
    void exposesOrgPasswordLoginContract() throws NoSuchMethodException {
        assertThat(AuthService.class.getMethod("loginByOrgPassword", OrgPasswordLoginReq.class))
                .isNotNull();
    }

    @Test
    void orgLoginOrganizationContainsOrgRoleContext() throws NoSuchMethodException {
        assertThat(OrgOrganizationResp.class.getMethod("getRoleType")).isNotNull();
        assertThat(OrgOrganizationResp.class.getMethod("getRoleTypeText")).isNotNull();
    }
}
