package com.yu.petrescue.organization.dto.req;

import com.yu.petrescue.common.dto.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Query request for current user's event participation records.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppEventParticipantPageReq extends PageQuery {
}
