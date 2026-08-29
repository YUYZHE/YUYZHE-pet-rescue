package com.yu.petrescue.common.api;

import cn.hutool.core.lang.Assert;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.yu.petrescue.common.exception.ErrorCode;
import com.yu.petrescue.common.exception.ServiceException;
import com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants;
import com.yu.petrescue.common.exception.util.ServiceExceptionUtil;
import lombok.Data;

import java.io.Serializable;
import java.util.Objects;

/**
 * 通用返回
 *
 * @param <T> 数据泛型
 */
@Data
public class ApiResponse<T> implements Serializable {

    /**
     * 错误码
     *
     * @see com.yu.petrescue.common.exception.ErrorCode#code()
     */
    private Integer code;
    /**
     * 错误提示，用户可阅读
     *
     * @see com.yu.petrescue.common.exception.ErrorCode#msg()
     */
    private String msg;
    /**
     * 返回数据
     */
    private T data;

    /**
     * 将传入的 result 对象，转换成另外一个泛型结果的对象
     * <p>
     * 因为 A 方法返回的 ApiResponse 对象，不满足调用其的 B 方法的返回，所以需要进行转换。
     *
     * @param result 传入的 result 对象
     * @param <T> 返回的泛型
     * @return 新的 ApiResponse 对象
     */
    public static <T> ApiResponse<T> error(ApiResponse<?> result) {
        return error(result.getCode(), result.getMsg());
    }

    public static <T> ApiResponse<T> error(Integer code, String message) {
        Assert.notEquals(GlobalErrorCodeConstants.SUCCESS.code(), code, "code 必须是错误的！");
        ApiResponse<T> result = new ApiResponse<>();
        result.code = code;
        result.msg = message;
        return result;
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode, Object... params) {
        Assert.notEquals(GlobalErrorCodeConstants.SUCCESS.code(), errorCode.code(), "code 必须是错误的！");
        ApiResponse<T> result = new ApiResponse<>();
        result.code = errorCode.code();
        result.msg = ServiceExceptionUtil.doFormat(errorCode.code(), errorCode.msg(), params);
        return result;
    }

    public static <T> ApiResponse<T> error(ErrorCode errorCode) {
        return error(errorCode.code(), errorCode.msg());
    }

    public static <T> ApiResponse<T> success(T data) {
        ApiResponse<T> result = new ApiResponse<>();
        result.code = GlobalErrorCodeConstants.SUCCESS.code();
        result.data = data;
        result.msg = "";
        return result;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return success(data);
    }

    public static ApiResponse<Void> ok() {
        return success(null);
    }

    public static boolean isSuccess(Integer code) {
        return Objects.equals(code, GlobalErrorCodeConstants.SUCCESS.code());
    }

    @JsonIgnore // 避免 jackson 序列化
    public boolean isSuccess() {
        return isSuccess(code);
    }

    @JsonIgnore // 避免 jackson 序列化
    public boolean isError() {
        return !isSuccess();
    }

    // ========= 和 Exception 异常体系集成 =========

    /**
     * 判断是否有异常。如果有，则抛出 {@link ServiceException} 异常
     */
    public void checkError() throws ServiceException {
        if (isSuccess()) {
            return;
        }
        // 业务异常
        throw new ServiceException(code, msg);
    }

    /**
     * 判断是否有异常。如果有，则抛出 {@link ServiceException} 异常
     * 如果没有，则返回 {@link #data} 数据
     */
    @JsonIgnore // 避免 jackson 序列化
    public T getCheckedData() {
        checkError();
        return data;
    }

    public static <T> ApiResponse<T> error(ServiceException serviceException) {
        return error(serviceException.getCode(), serviceException.getMessage());
    }
}
