package com.yu.petrescue.animal.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.yu.petrescue.animal.dto.req.AppAnimalPageReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalHealthRecordSaveReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalMediaCreateReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalPageReq;
import com.yu.petrescue.animal.dto.req.OrgAnimalSaveReq;
import com.yu.petrescue.animal.dto.resp.AnimalHealthRecordResp;
import com.yu.petrescue.animal.dto.resp.AnimalMediaResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalDetailContextResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalDetailResp;
import com.yu.petrescue.animal.dto.resp.AppAnimalListResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalDetailResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalResp;
import com.yu.petrescue.animal.dto.resp.OrgAnimalStatusCountResp;
import com.yu.petrescue.animal.entity.AnimalEntity;
import com.yu.petrescue.recommendation.dto.req.AppRecommendationPageReq;

import java.util.List;

/**
 * Animal 统一服务接口。
 */
public interface AnimalService extends IService<AnimalEntity> {

    // ==================== 用户端业务方法 ====================

    IPage<AppAnimalListResp> appPage(AppAnimalPageReq req);

    AppAnimalDetailResp appDetail(Long id);

    AppAnimalDetailContextResp appDetailContext(Long id, AppRecommendationPageReq recommendationReq);

    // ==================== 机构端业务方法 ====================

    IPage<OrgAnimalResp> orgPage(Long operatorId, OrgAnimalPageReq req);

    OrgAnimalDetailResp orgDetail(Long operatorId, Long id);

    OrgAnimalResp orgCreate(Long operatorId, OrgAnimalSaveReq req);

    OrgAnimalResp orgUpdate(Long operatorId, OrgAnimalSaveReq req);

    OrgAnimalResp orgUpdateStatus(Long operatorId, Long id, Integer status);

    void orgDelete(Long operatorId, Long id);

    List<OrgAnimalStatusCountResp> orgStatusCount(Long operatorId);

    AnimalMediaResp orgAddMedia(Long operatorId, Long animalId, OrgAnimalMediaCreateReq req);

    void orgDeleteMedia(Long operatorId, Long animalId, Long mediaId);

    void orgSetMediaCover(Long operatorId, Long animalId, Long mediaId);

    List<AnimalHealthRecordResp> orgListHealthRecords(Long operatorId, Long animalId);

    AnimalHealthRecordResp orgAddHealthRecord(Long operatorId, Long animalId, OrgAnimalHealthRecordSaveReq req);

    AnimalHealthRecordResp orgUpdateHealthRecord(Long operatorId, Long animalId, Long recordId, OrgAnimalHealthRecordSaveReq req);

    void orgDeleteHealthRecord(Long operatorId, Long animalId, Long recordId);
}
