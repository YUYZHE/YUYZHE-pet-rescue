package com.yu.petrescue.common.exception;

import com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants;

/**
 * 错误码对象
 * <p>
 * 全局错误码，占用 [0, 999], 参见 {@link GlobalErrorCodeConstants}
 * <p>
 * TODO 错误码设计成对象的原因，为未来的 i18 国际化做准备
 *
 * @param code 错误码
 * @param msg  错误提示
 */
public record ErrorCode(Integer code, String msg) {

}