package com.yu.petrescue.volunteer.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import com.yu.petrescue.volunteer.dto.req.AppVolunteerOrganizationQueryReq;
import com.yu.petrescue.volunteer.dto.resp.AppVolunteerOrganizationResp;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class VolunteerServiceImplTest {

    @Test
    void organizationComparatorPrioritizesRequestedCityBeforeDistance() {
        VolunteerServiceImpl service = new VolunteerServiceImpl(null, null, null, null, null);
        AppVolunteerOrganizationQueryReq req = new AppVolunteerOrganizationQueryReq();
        req.setCity("青岛市");
        req.setLatitude(new BigDecimal("36.0671"));
        req.setLongitude(new BigDecimal("120.3826"));

        AppVolunteerOrganizationResp qingdao = organization(1L, "青岛同城机构", "青岛市", null);
        AppVolunteerOrganizationResp shenzhen = organization(2L, "深圳近距离机构", "深圳市", new BigDecimal("1.00"));

        List<AppVolunteerOrganizationResp> organizations = new ArrayList<>(List.of(shenzhen, qingdao));
        Comparator<AppVolunteerOrganizationResp> comparator = ReflectionTestUtils.invokeMethod(
                service, "organizationOptionComparator", req);

        organizations.sort(comparator);

        assertThat(organizations)
                .extracting(AppVolunteerOrganizationResp::getName)
                .containsExactly("青岛同城机构", "深圳近距离机构");
    }

    private AppVolunteerOrganizationResp organization(Long id, String name, String city, BigDecimal distanceKm) {
        AppVolunteerOrganizationResp resp = new AppVolunteerOrganizationResp();
        resp.setId(id);
        resp.setName(name);
        resp.setCity(city);
        resp.setDistanceKm(distanceKm);
        resp.setCanApply(true);
        return resp;
    }
}
