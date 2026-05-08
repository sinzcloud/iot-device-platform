package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * 设备影子更新请求。desiredJson 表示云端期望状态，reportedJson 表示设备实际上报状态。
 */
public record ShadowUpdateRequest(String desiredJson, String reportedJson) {}
