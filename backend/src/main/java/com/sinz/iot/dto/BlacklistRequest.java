package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 设备拉黑请求。用于吊销被盗、破解或异常设备的接入权限。
 */
public record BlacklistRequest(@NotBlank String sn, @NotBlank String reason) {}
