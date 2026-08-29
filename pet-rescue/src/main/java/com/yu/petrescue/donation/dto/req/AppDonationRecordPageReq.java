package com.yu.petrescue.donation.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Query request for current user's donation records.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppDonationRecordPageReq extends PageQuery {
}
