package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 激活请求。设备首次联网时使用 SN、ProductKey、芯片号和签名证明自己是合法出货设备。
 */
public record ActivateRequest(@NotBlank String sn, @NotBlank String productKey, @NotBlank String deviceName, @NotBlank String signature, String firmwareVersion, String mac, String chipId, String ip) {}
