package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * PCBA 烧录请求。模拟工厂生产阶段写入 SN、MAC、ChipId 并进入出货白名单。
 */
public record PcbaBurnRequest(@NotBlank String productKey, @NotBlank String batchNo, @NotBlank String sn, @NotBlank String mac, @NotBlank String chipId, String model, String region) {}
