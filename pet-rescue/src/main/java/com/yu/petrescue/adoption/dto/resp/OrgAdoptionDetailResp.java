package com.yu.petrescue.adoption.dto.resp;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端领养申请详情响应。
 * <p>
 * 字段与 AppAdoptionDetailResp 相同，继承即可。
 * 后续如需扩展机构特有字段（如审核操作历史、内部备注等），直接在此类添加。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAdoptionDetailResp extends AppAdoptionDetailResp {
}
