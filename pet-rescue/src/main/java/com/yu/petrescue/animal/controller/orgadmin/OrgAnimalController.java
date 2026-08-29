package com.yu.petrescue.animal.controller.orgadmin;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.animal.dto.req.OrgAnimalHealthRecordSaveReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalMediaCreateReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalPageReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalSaveReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalStatusReq;
import com.yu.petrescue.animal.dto.resp.AnimalHealthRecordResp;
import com.yu.petrescue.animal.dto.resp.AnimalMediaResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalDetailResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalStatusCountResp;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 机构端动物管理控制器。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/org-admin/animals")
public class OrgAnimalController {

    private final AnimalService animalService;

    @PostMapping("/page")
    public ApiResponse<IPage<OrgAnimalResp>> page(@Valid @RequestBody OrgAnimalPageReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgPage(operatorId, req));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrgAnimalDetailResp> detail(@PathVariable @NotNull @Positive Long id) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgDetail(operatorId, id));
    }

    @GetMapping("/status-count")
    public ApiResponse<List<OrgAnimalStatusCountResp>> statusCount() {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgStatusCount(operatorId));
    }

    @PostMapping("/{id}/media")
    public ApiResponse<AnimalMediaResp> addMedia(@PathVariable @NotNull @Positive Long id,
                                                 @Valid @RequestBody OrgAnimalMediaCreateReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgAddMedia(operatorId, id, req));
    }

    @DeleteMapping("/{id}/media/{mediaId}")
    public ApiResponse<Void> deleteMedia(@PathVariable @NotNull @Positive Long id,
                                         @PathVariable @NotNull @Positive Long mediaId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        animalService.orgDeleteMedia(operatorId, id, mediaId);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/media/{mediaId}/cover")
    public ApiResponse<Void> setMediaCover(@PathVariable @NotNull @Positive Long id,
                                           @PathVariable @NotNull @Positive Long mediaId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        animalService.orgSetMediaCover(operatorId, id, mediaId);
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/health-records")
    public ApiResponse<List<AnimalHealthRecordResp>> listHealthRecords(@PathVariable @NotNull @Positive Long id) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgListHealthRecords(operatorId, id));
    }

    @PostMapping("/{id}/health-records")
    public ApiResponse<AnimalHealthRecordResp> addHealthRecord(@PathVariable @NotNull @Positive Long id,
                                                               @Valid @RequestBody OrgAnimalHealthRecordSaveReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgAddHealthRecord(operatorId, id, req));
    }

    @PutMapping("/{id}/health-records/{recordId}")
    public ApiResponse<AnimalHealthRecordResp> updateHealthRecord(@PathVariable @NotNull @Positive Long id,
                                                                   @PathVariable @NotNull @Positive Long recordId,
                                                                   @Valid @RequestBody OrgAnimalHealthRecordSaveReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgUpdateHealthRecord(operatorId, id, recordId, req));
    }

    @DeleteMapping("/{id}/health-records/{recordId}")
    public ApiResponse<Void> deleteHealthRecord(@PathVariable @NotNull @Positive Long id,
                                                @PathVariable @NotNull @Positive Long recordId) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        animalService.orgDeleteHealthRecord(operatorId, id, recordId);
        return ApiResponse.success(null);
    }

    @PostMapping
    public ApiResponse<OrgAnimalResp> create(@Valid @RequestBody OrgAnimalSaveReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgCreate(operatorId, req));
    }

    @PutMapping("/{id}")
    public ApiResponse<OrgAnimalResp> update(@PathVariable @NotNull @Positive Long id,
                                             @Valid @RequestBody OrgAnimalSaveReq req) {
        req.setId(id);
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgUpdate(operatorId, req));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<OrgAnimalResp> updateStatus(@PathVariable @NotNull @Positive Long id,
                                                   @RequestBody OrgAnimalStatusReq req) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        return ApiResponse.success(animalService.orgUpdateStatus(operatorId, id, req.getStatus()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable @NotNull @Positive Long id) {
        Long operatorId = StpUtil.getLoginIdAsLong();
        animalService.orgDelete(operatorId, id);
        return ApiResponse.success(null);
    }
}
