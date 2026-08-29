package com.yu.petrescue.recommendation.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.recommendation.dto.req.AppFavoriteAnimalPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppFavoriteAnimalResp;
import com.yu.petrescue.recommendation.service.UserAnimalInteractionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * App端动物交互控制器
 * <p>
 * 提供用户对动物的收藏、取消收藏、收藏状态查询、
 * 以及行为记录（浏览、跳过、分享等）等交互接口。
 * 这些行为数据会被推荐算法用于计算个性化推荐结果。
 * </p>
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/app")
public class AppAnimalInteractionController {

    private final UserAnimalInteractionService userAnimalInteractionService;

    /**
     * 分页查询当前用户的收藏动物列表
     *
     * @param req 收藏动物分页请求
     * @return 收藏动物分页列表响应
     */
    @GetMapping("/user/favorites/page")
    public ApiResponse<IPage<AppFavoriteAnimalResp>> pageFavorites(@Valid AppFavoriteAnimalPageReq req) {
        return ApiResponse.success(userAnimalInteractionService.pageCurrentUserFavorites(req));
    }

    /**
     * 收藏动物
     * <p>
     * 将指定动物添加到当前用户的收藏列表中，
     * 收藏行为会被记录并用于推荐算法计算。
     * </p>
     *
     * @param animalId 动物ID
     * @return 操作是否成功
     */
    @PostMapping("/animals/{animalId}/favorite")
    public ApiResponse<Boolean> favorite(@PathVariable @NotNull @Positive Long animalId) {
        return ApiResponse.success(userAnimalInteractionService.favorite(animalId));
    }

    /**
     * 取消收藏动物
     * <p>
     * 从当前用户的收藏列表中移除指定动物。
     * </p>
     *
     * @param animalId 动物ID
     * @return 操作是否成功
     */
    @DeleteMapping("/animals/{animalId}/favorite")
    public ApiResponse<Boolean> unfavorite(@PathVariable @NotNull @Positive Long animalId) {
        return ApiResponse.success(userAnimalInteractionService.unfavorite(animalId));
    }

    /**
     * 查询动物收藏状态
     * <p>
     * 检查当前用户是否已收藏指定动物。
     * </p>
     *
     * @param animalId 动物ID
     * @return 是否已收藏
     */
    @GetMapping("/animals/{animalId}/favorite/status")
    public ApiResponse<Boolean> favoriteStatus(@PathVariable @NotNull @Positive Long animalId) {
        return ApiResponse.success(userAnimalInteractionService.isFavorited(animalId));
    }

    /**
     * 记录用户对动物的行为
     * <p>
     * 记录当前用户对指定动物的行为（如浏览、跳过、分享等），
     * 行为数据会被推荐算法用于计算个性化推荐结果。
     * </p>
     *
     * @param animalId   动物ID
     * @param actionType 行为类型（view/favorite/apply/skip/share）
     * @return 操作结果
     */
    @PostMapping("/animals/{animalId}/interactions/{actionType}")
    public ApiResponse<Void> recordAction(@PathVariable @NotNull @Positive Long animalId,
                                          @PathVariable @NotBlank String actionType) {
        userAnimalInteractionService.recordAction(animalId, actionType);
        return ApiResponse.ok();
    }
}
