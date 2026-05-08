package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * OTA 灰度活动请求。支持按百分比、批次、地区、型号筛选设备。
 */
public record OtaCampaignRequest(@NotNull Long packageId, @NotBlank String productKey, String name, String strategy, Integer percentage, String batchNos, String regions, String models) {}
