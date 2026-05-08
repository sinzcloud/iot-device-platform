package com.sinz.iot.dto;

/**
 * 统一接口返回对象。
 *
 * @param code    业务状态码，0 表示成功
 * @param message 响应消息
 * @param data    响应数据
 * @param <T>     数据类型
 */
public record ApiResult<T>(int code, String message, T data) {

    /**
     * 构造成功响应。
     *
     * @param data 响应数据
     * @param <T>  数据类型
     * @return 成功响应
     */
    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(0, "ok", data);
    }

    /**
     * 构造失败响应。
     *
     * @param message 错误消息
     * @param <T>     数据类型
     * @return 失败响应
     */
    public static <T> ApiResult<T> fail(String message) {
        return new ApiResult<>(500, message, null);
    }
}
