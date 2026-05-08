package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 设备绑定请求。用于把设备绑定到用户、家长或家庭账号。
 */
public record BindRequest(@NotBlank String sn, @NotNull Long userId) {}
