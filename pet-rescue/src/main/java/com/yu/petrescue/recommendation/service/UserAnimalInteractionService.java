package com.yu.petrescue.recommendation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.recommendation.dto.req.AppFavoriteAnimalPageReq;
import com.yu.petrescue.recommendation.dto.resp.AppFavoriteAnimalResp;
import com.yu.petrescue.recommendation.entity.UserAnimalInteractionEntity;

/**
 * 用户与动物交互行为服务接口。
 */
public interface UserAnimalInteractionService extends IService<UserAnimalInteractionEntity> {

    String ACTION_VIEW = "view";
    String ACTION_FAVORITE = "favorite";
    String ACTION_APPLY = "apply";
    String ACTION_SKIP = "skip";
    String ACTION_SHARE = "share";

    IPage<AppFavoriteAnimalResp> pageCurrentUserFavorites(AppFavoriteAnimalPageReq req);

    boolean favorite(Long animalId);

    boolean unfavorite(Long animalId);

    boolean isFavorited(Long animalId);

    void recordAction(Long animalId, String actionType);

    long countFavorites(Long userId);
}
