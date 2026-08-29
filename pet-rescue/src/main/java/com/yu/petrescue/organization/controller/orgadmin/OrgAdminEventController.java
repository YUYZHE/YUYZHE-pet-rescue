package com.yu.petrescue.organization.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.organization.dto.req.OrgEventPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantAuditReq;
import com.yu.petrescue.organization.dto.req.OrgEventParticipantPageReq;
import com.yu.petrescue.organization.dto.req.OrgEventSaveReq;
import com.yu.petrescue.organization.dto.req.OrgEventStatusReq;
import com.yu.petrescue.organization.dto.resp.OrgEventParticipantResp;
import com.yu.petrescue.organization.dto.resp.OrgEventResp;
import com.yu.petrescue.organization.service.EventParticipantService;
import com.yu.petrescue.organization.service.EventService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 机构端公益活动管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/events")
public class OrgAdminEventController {

    private final EventService eventService;
    private final EventParticipantService eventParticipantService;

    /**
     * 分页查询机构活动。
     */
    @PostMapping("/page")
    public ApiResponse<IPage<OrgEventResp>> page(@Valid @RequestBody OrgEventPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.orgPage(operatorId, req));
    }

    /**
     * 查询机构活动详情。
     */
    @GetMapping("/{id}")
    public ApiResponse<OrgEventResp> detail(@PathVariable("id") @NotNull @Positive Long id,
                                            @RequestParam("organizationId") @NotNull @Positive Long organizationId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.orgDetail(operatorId, id, organizationId));
    }

    /**
     * 创建机构活动。
     */
    @PostMapping
    public ApiResponse<OrgEventResp> create(@Valid @RequestBody OrgEventSaveReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.orgCreate(operatorId, req));
    }

    /**
     * 更新机构活动。
     */
    @PutMapping("/{id}")
    public ApiResponse<OrgEventResp> update(@PathVariable("id") @NotNull @Positive Long id,
                                            @Valid @RequestBody OrgEventSaveReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.orgUpdate(operatorId, id, req));
    }

    /**
     * 更新活动状态。
     */
    @PutMapping("/{id}/status")
    public ApiResponse<OrgEventResp> updateStatus(@PathVariable("id") @NotNull @Positive Long id,
                                                  @Valid @RequestBody OrgEventStatusReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventService.orgUpdateStatus(operatorId, id, req));
    }

    /**
     * 分页查询活动报名记录。
     */
    @PostMapping("/{id}/participants/page")
    public ApiResponse<IPage<OrgEventParticipantResp>> participantPage(
            @PathVariable("id") @NotNull @Positive Long id,
            @Valid @RequestBody OrgEventParticipantPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventParticipantService.orgPage(operatorId, id, req));
    }

    /**
     * 审核或标记活动报名记录。
     */
    @PostMapping("/{eventId}/participants/{participantId}/audit")
    public ApiResponse<OrgEventParticipantResp> auditParticipant(
            @PathVariable("eventId") @NotNull @Positive Long eventId,
            @PathVariable("participantId") @NotNull @Positive Long participantId,
            @Valid @RequestBody OrgEventParticipantAuditReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(eventParticipantService.orgAudit(operatorId, eventId, participantId, req));
    }
}
