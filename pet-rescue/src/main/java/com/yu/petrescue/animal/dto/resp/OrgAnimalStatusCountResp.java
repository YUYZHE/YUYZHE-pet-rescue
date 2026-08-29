package com.yu.petrescue.animal.dto.resp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 动物状态数量统计。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrgAnimalStatusCountResp {

    /** 状态值 (0=草稿,1=可领养,2=已预约,3=试养中,4=已领养,5=已下架) */
    private Integer status;

    /** 该状态的动物数量 */
    private Long count;
}
