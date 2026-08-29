package com.yu.petrescue.animal.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.animal.dto.req.AppAnimalPageReq;
import com.yu.petrescue.animal.dto.resp.AppAnimalDetailContextResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalDetailResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalListResp;
import com.yu.petrescue.animal.service.AnimalService;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public animal browsing endpoints for the mobile app.
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app/animals")
public class AppAnimalController {

    private final AnimalService animalService;

    @GetMapping("/page")
    public ApiResponse<IPage<AppAnimalListResp>> page(@Valid AppAnimalPageReq req) {
        return ApiResponse.success(animalService.appPage(req));
    }

    @GetMapping("/{id}")
    public ApiResponse<AppAnimalDetailResp> detail(@PathVariable @NotNull @Positive Long id) {
        return ApiResponse.success(animalService.appDetail(id));
    }

    @GetMapping("/{id}/context")
    public ApiResponse<AppAnimalDetailContextResp> detailContext(@PathVariable @NotNull @Positive Long id,
                                                                  @Valid AppRecommendationPageReq req) {
        return ApiResponse.success(animalService.appDetailContext(id, req));
    }
}
