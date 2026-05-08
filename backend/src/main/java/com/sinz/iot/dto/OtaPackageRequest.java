package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * OTA 固件包创建请求。包含版本、下载地址、SHA256、签名和回滚版本。
 */
public record OtaPackageRequest(@NotBlank String productKey, @NotBlank String version, @NotBlank String url, @NotBlank String sha256, @NotBlank String signature, String signatureAlg, String model, String minVersion, String rollbackVersion, Long sizeBytes, String changelog, Boolean forceUpgrade) {}
