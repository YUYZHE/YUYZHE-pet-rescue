package com.yu.petrescue.adoption.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Query request for current user's adoption records.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppAdoptionRecordPageReq extends PageQuery {

    /**
     * apply/trial/agreement/checkin.
     */
    private String tab;
}
