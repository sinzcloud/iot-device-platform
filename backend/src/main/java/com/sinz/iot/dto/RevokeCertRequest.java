package com.sinz.iot.dto;

import jakarta.validation.constraints.NotBlank;

/** 证书吊销请求。 */
public record RevokeCertRequest(
        @NotBlank String certSerial,
        @NotBlank String reason
) {}
