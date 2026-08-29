package com.yu.petrescue.volunteer.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerApplicationPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerAuditReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerPageReq;
import com.yu.petrescue.volunteer.dto.req.OrgVolunteerUpdateReq;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerApplicationResp;
import com.yu.petrescue.volunteer.dto.resp.OrgVolunteerResp;
import com.yu.petrescue.volunteer.service.VolunteerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端志愿者管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/volunteers")
public class OrgAdminVolunteerController {

    private final VolunteerService volunteerService;

    /**
     * 分页查询志愿者申请。
     */
    @PostMapping("/applications/page")
    public ApiResponse<IPage<OrgVolunteerApplicationResp>> applicationPage(
            @Valid @RequestBody OrgVolunteerApplicationPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.orgApplicationPage(operatorId, req));
    }

    /**
     * 审核志愿者申请。
     */
    @PostMapping("/applications/{id}/audit")
    public ApiResponse<OrgVolunteerApplicationResp> auditApplication(
            @PathVariable("id") @NotNull @Positive Long id,
            @Valid @RequestBody OrgVolunteerAuditReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.orgAuditApplication(operatorId, id, req));
    }

    /**
     * 分页查询志愿者成员。
     */
    @PostMapping("/members/page")
    public ApiResponse<IPage<OrgVolunteerResp>> memberPage(@Valid @RequestBody OrgVolunteerPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.orgMemberPage(operatorId, req));
    }

    /**
     * 更新志愿者成员信息。
     */
    @PutMapping("/members/{id}")
    public ApiResponse<OrgVolunteerResp> updateMember(
            @PathVariable("id") @NotNull @Positive Long id,
            @Valid @RequestBody OrgVolunteerUpdateReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(volunteerService.orgUpdateMember(operatorId, id, req));
    }
}
