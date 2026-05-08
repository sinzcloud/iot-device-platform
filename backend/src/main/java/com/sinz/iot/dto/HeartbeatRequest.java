package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 设备上线/心跳请求。真实项目中该数据通常来自 MQTT WebHook 或设备上报 Topic。
 */
public record HeartbeatRequest(String sn, String firmwareVersion, String ip) {}
