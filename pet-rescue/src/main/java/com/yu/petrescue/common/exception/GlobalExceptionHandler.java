package com.yu.petrescue.common.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.yu.petrescue.common.api.ApiResponse;
import com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.concurrent.UncheckedExecutionException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.List;

import static com.yu.petrescue.common.exception.enums.GlobalErrorCodeConstants.*;

/**
 * 全局异常处理器。
 *
 * <p>设计上参考芋道风格：业务主动抛 {@link ServiceException}，这里统一转成 {@link ApiResponse}。
 * 参数错误只打印简短 warn，未知异常打印 error 堆栈，避免控制台被可预期业务异常刷屏。</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 给 Filter 等非 MVC 调用链复用的兜底转换入口。
     */
    public ApiResponse<?> allExceptionHandler(HttpServletRequest request, Throwable ex) {
        if (ex instanceof ServiceException serviceException) {
            return serviceExceptionHandler(serviceException);
        }
        if (ex instanceof MissingServletRequestParameterException exception) {
            return missingServletRequestParameterExceptionHandler(exception);
        }
        if (ex instanceof MethodArgumentTypeMismatchException exception) {
            return methodArgumentTypeMismatchExceptionHandler(exception);
        }
        if (ex instanceof MethodArgumentNotValidException exception) {
            return methodArgumentNotValidExceptionHandler(exception);
        }
        if (ex instanceof BindException exception) {
            return bindExceptionHandler(exception);
        }
        if (ex instanceof ConstraintViolationException exception) {
            return constraintViolationExceptionHandler(exception);
        }
        if (ex instanceof HttpMessageNotReadableException exception) {
            return httpMessageNotReadableExceptionHandler(exception);
        }
        if (ex instanceof NoHandlerFoundException exception) {
            return noHandlerFoundExceptionHandler(exception);
        }
        if (ex instanceof HttpRequestMethodNotSupportedException exception) {
            return httpRequestMethodNotSupportedExceptionHandler(exception);
        }
        if (ex instanceof HttpMediaTypeNotSupportedException exception) {
            return httpMediaTypeNotSupportedExceptionHandler(exception);
        }
        if (ex instanceof MaxUploadSizeExceededException exception) {
            return maxUploadSizeExceededExceptionHandler(exception);
        }
        if (ex instanceof NotLoginException exception) {
            return notLoginExceptionHandler(exception);
        }
        return defaultExceptionHandler(request, ex);
    }

    @ExceptionHandler(ServiceException.class)
    public ApiResponse<?> serviceExceptionHandler(ServiceException ex) {
        log.warn("业务异常：code={}，msg={}", ex.getCode(), ex.getMessage());
        return ApiResponse.error(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ApiResponse<?> missingServletRequestParameterExceptionHandler(MissingServletRequestParameterException ex) {
        log.warn("请求参数缺失：{}", ex.getParameterName());
        return ApiResponse.error(BAD_REQUEST.code(), "请求参数缺失：" + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ApiResponse<?> methodArgumentTypeMismatchExceptionHandler(MethodArgumentTypeMismatchException ex) {
        log.warn("请求参数类型错误：name={}，value={}", ex.getName(), ex.getValue());
        return ApiResponse.error(BAD_REQUEST.code(), "请求参数类型错误：" + ex.getName());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<?> methodArgumentNotValidExceptionHandler(MethodArgumentNotValidException ex) {
        String message = getBindingErrorMessage(ex.getBindingResult().getFieldError(), ex.getBindingResult().getAllErrors());
        log.warn("请求体参数校验失败：{}", message);
        return ApiResponse.error(BAD_REQUEST.code(), message);
    }

    @ExceptionHandler(BindException.class)
    public ApiResponse<?> bindExceptionHandler(BindException ex) {
        String message = getBindingErrorMessage(ex.getFieldError(), ex.getAllErrors());
        log.warn("请求参数绑定失败：{}", message);
        return ApiResponse.error(BAD_REQUEST.code(), message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ApiResponse<?> constraintViolationExceptionHandler(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .findFirst()
                .map(ConstraintViolation::getMessage)
                .orElse(BAD_REQUEST.msg());
        log.warn("请求参数约束校验失败：{}", message);
        return ApiResponse.error(BAD_REQUEST.code(), message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<?> httpMessageNotReadableExceptionHandler(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof InvalidFormatException invalidFormatException) {
            log.warn("JSON 参数类型错误：value={}", invalidFormatException.getValue());
            return ApiResponse.error(BAD_REQUEST.code(), "请求参数类型错误：" + invalidFormatException.getValue());
        }
        if (StrUtil.startWith(ex.getMessage(), "Required request body is missing")) {
            return ApiResponse.error(BAD_REQUEST.code(), "请求体不能为空");
        }
        log.warn("请求体读取失败：{}", ex.getMessage());
        return ApiResponse.error(BAD_REQUEST.code(), "请求体格式不正确");
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ApiResponse<?> noHandlerFoundExceptionHandler(NoHandlerFoundException ex) {
        log.warn("请求地址不存在：{}", ex.getRequestURL());
        return ApiResponse.error(NOT_FOUND.code(), "请求地址不存在：" + ex.getRequestURL());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ApiResponse<?> httpRequestMethodNotSupportedExceptionHandler(HttpRequestMethodNotSupportedException ex) {
        log.warn("请求方法不支持：{}", ex.getMethod());
        return ApiResponse.error(METHOD_NOT_ALLOWED.code(), "请求方法不正确：" + ex.getMethod());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ApiResponse<?> httpMediaTypeNotSupportedExceptionHandler(HttpMediaTypeNotSupportedException ex) {
        log.warn("请求 Content-Type 不支持：{}", ex.getContentType());
        return ApiResponse.error(BAD_REQUEST.code(), "请求类型不正确：" + ex.getContentType());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ApiResponse<?> maxUploadSizeExceededExceptionHandler(MaxUploadSizeExceededException ex) {
        log.warn("上传文件过大：{}", ex.getMessage());
        return ApiResponse.error(BAD_REQUEST.code(), "上传文件过大，请调整后重试");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ApiResponse<?> dataIntegrityViolationExceptionHandler(DataIntegrityViolationException ex) {
        log.warn("数据库约束冲突：{}", ex.getMostSpecificCause().getMessage());
        return ApiResponse.error(BAD_REQUEST.code(), "数据已存在或不满足约束");
    }

    @ExceptionHandler(NotLoginException.class)
    public ApiResponse<?> notLoginExceptionHandler(NotLoginException ex) {
        log.warn("未登录或 token 无效：{}", ex.getMessage());
        return ApiResponse.error(GlobalErrorCodeConstants.UNAUTHORIZED);
    }

    @ExceptionHandler(UncheckedExecutionException.class)
    public ApiResponse<?> uncheckedExecutionExceptionHandler(HttpServletRequest request, UncheckedExecutionException ex) {
        return allExceptionHandler(request, ex.getCause());
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<?> defaultExceptionHandler(HttpServletRequest request, Throwable ex) {
        if (ex.getCause() instanceof ServiceException serviceException) {
            return serviceExceptionHandler(serviceException);
        }
        String uri = request == null ? "unknown" : request.getRequestURI();
        log.error("系统异常：uri={}", uri, ex);
        return ApiResponse.error(INTERNAL_SERVER_ERROR);
    }

    private String getBindingErrorMessage(FieldError fieldError, List<ObjectError> allErrors) {
        if (fieldError != null && StrUtil.isNotBlank(fieldError.getDefaultMessage())) {
            return fieldError.getDefaultMessage();
        }
        if (CollUtil.isNotEmpty(allErrors)) {
            String message = allErrors.get(0).getDefaultMessage();
            if (StrUtil.isNotBlank(message)) {
                return message;
            }
        }
        return BAD_REQUEST.msg();
    }
}
