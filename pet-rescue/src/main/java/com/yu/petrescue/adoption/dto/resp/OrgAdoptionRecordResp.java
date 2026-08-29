package com.yu.petrescue.adoption.dto.resp;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端领养申请列表响应。
 * <p>
 * 字段与 AppAdoptionRecordResp 相同，继承即可。
 * 后续如需扩展机构特有字段（如审核备注、处理人等），直接在此类添加。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAdoptionRecordResp extends AppAdoptionRecordResp {
}
