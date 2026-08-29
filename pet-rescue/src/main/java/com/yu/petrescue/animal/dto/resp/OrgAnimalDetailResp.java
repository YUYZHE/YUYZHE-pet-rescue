package com.yu.petrescue.animal.dto.resp;

import java.time.LocalDate;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端动物详情响应（含媒体列表和最新健康记录）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAnimalDetailResp extends AppAnimalListResp {

    /** 媒体列表 */
    private List<AnimalMediaResp> mediaList;

    /** 最新健康记录 */
    private AnimalHealthRecordResp latestHealthRecord;

    /** 当前活跃的领养申请数 */
    private Integer activeApplicationCount;

    // ===== 扩展字段（AppAnimalListResp 中没有的） =====

    private LocalDate rescueDate;
    private String intakeReason;
    private Integer viewCount;
    private Integer activityLevel;
    private Integer careDifficulty;
    private Integer goodWithChildren;
    private Integer goodWithElderly;
    private Integer needCompanyLevel;
}
