package com.sinz.iot.dto;

import jakarta.validation.constraints.NotBlank;

/** 设备证书认证与防克隆校验请求。 */
public record CertificateAuthRequest(
        @NotBlank String sn,
        @NotBlank String certSerial,
        @NotBlank String chipId,
        String attestationNonce,
        String attestationSignature
) {}
