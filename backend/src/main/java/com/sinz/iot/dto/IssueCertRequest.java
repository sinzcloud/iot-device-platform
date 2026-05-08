package com.sinz.iot.dto;

import jakarta.validation.constraints.NotBlank;

/** 设备证书签发请求。 */
public record IssueCertRequest(
        @NotBlank String sn,
        @NotBlank String chipId,
        String secureElementType,
        Integer validDays
) {}
