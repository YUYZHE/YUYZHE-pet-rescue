package com.yu.petrescue.adoption.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionStatusUpdateReq;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionDetailResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionRecordResp;
import com.yu.petrescue.adoption.service.AdoptionApplicationService;
import com.yu.petrescue.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端领养申请管理控制器。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/adoptions")
public class OrgAdminAdoptionController {

    private final AdoptionApplicationService adoptionApplicationService;

    @PostMapping("/page")
    public ApiResponse<IPage<OrgAdoptionRecordResp>> page(@Valid @RequestBody OrgAdoptionPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.orgPage(operatorId, req));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrgAdoptionDetailResp> detail(@PathVariable @NotNull @Positive Long id,
                                                     @RequestParam @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.orgDetail(operatorId, organizationId, id));
    }

    @PostMapping("/{id}/status")
    public ApiResponse<OrgAdoptionDetailResp> updateStatus(@PathVariable @NotNull @Positive Long id,
                                                           @Valid @RequestBody OrgAdoptionStatusUpdateReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionApplicationService.orgUpdateStatus(operatorId, id, req));
    }
}
