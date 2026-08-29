package com.yu.petrescue.animal.dto.resp;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 机构端动物列表响应（继承 App 端字段，后续可扩展机构特有字段）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OrgAnimalResp extends AppAnimalListResp {
}
