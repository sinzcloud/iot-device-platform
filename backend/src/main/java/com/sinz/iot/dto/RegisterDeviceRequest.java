package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 手工登记设备请求。用于后台导入已有设备或测试设备。
 */
public record RegisterDeviceRequest(@NotBlank String sn, @NotBlank String productKey, @NotBlank String deviceName, @NotBlank String deviceSecret, String firmwareVersion, String mac, String chipId, String batchNo, String model, String region) {}
