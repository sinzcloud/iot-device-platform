package com.sinz.iot.config;

import com.sinz.iot.dto.ApiResult;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器。
 *
 * <p>统一把业务异常、参数校验异常转换为前端容易展示的 ApiResult，避免页面直接看到堆栈。</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理常见业务异常。
     *
     * @param e 异常对象
     * @return 标准失败响应
     */
    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ApiResult<Void> handleBusinessException(RuntimeException e) {
        return ApiResult.fail(e.getMessage());
    }

    /**
     * 处理参数校验异常。
     *
     * @param e 参数异常
     * @return 标准失败响应
     */
    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class})
    public ApiResult<Void> handleValidationException(Exception e) {
        return ApiResult.fail("参数校验失败：" + e.getMessage());
    }

    /**
     * 处理 JSON 格式错误。
     *
     * @param e JSON 解析异常
     * @return 标准失败响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResult<Void> handleJsonException(HttpMessageNotReadableException e) {
        return ApiResult.fail("请求 JSON 格式不正确");
    }

    /**
     * 兜底处理未知异常。
     *
     * @param e 异常对象
     * @return 标准失败响应
     */
    @ExceptionHandler(Exception.class)
    public ApiResult<Void> handleException(Exception e) {
        return ApiResult.fail("系统异常：" + e.getMessage());
    }
}
