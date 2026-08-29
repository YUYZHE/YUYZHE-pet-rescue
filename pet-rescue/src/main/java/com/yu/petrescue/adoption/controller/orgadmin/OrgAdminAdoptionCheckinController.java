package com.yu.petrescue.adoption.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinPageReq;
import com.yu.petrescue.adoption.dto.req.OrgAdoptionCheckinRemarkReq;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinResp;
import com.yu.petrescue.adoption.dto.resp.OrgAdoptionCheckinSummaryResp;
import com.yu.petrescue.adoption.service.AdoptionCheckinService;
import com.yu.petrescue.common.api.ApiResponse;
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
 * 机构端领养回访管理控制器。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/adoption-checkins")
public class OrgAdminAdoptionCheckinController {

    private final AdoptionCheckinService adoptionCheckinService;

    /**
     * 分页查询本机构回访记录。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<OrgAdoptionCheckinResp>> page(@Valid @RequestBody OrgAdoptionCheckinPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionCheckinService.orgPage(operatorId, req));
    }

    /**
     * 按领养申请聚合查询本机构回访。
     */
    @PostMapping("/summary/page")
    public ApiResponse<IPage<OrgAdoptionCheckinSummaryResp>> summaryPage(@Valid @RequestBody OrgAdoptionCheckinPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionCheckinService.orgSummaryPage(operatorId, req));
    }

    /**
     * 更新回访备注。
     */
    @PutMapping("/{id}/remark")
    public ApiResponse<OrgAdoptionCheckinResp> updateRemark(@PathVariable("id") @NotNull @Positive Long id,
                                                            @Valid @RequestBody OrgAdoptionCheckinRemarkReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(adoptionCheckinService.orgUpdateRemark(operatorId, id, req));
    }
}
