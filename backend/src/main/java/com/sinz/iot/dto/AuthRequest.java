package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * MQTT 认证请求。EMQX HTTP Auth 会把 clientId、username、password 转发到该模型。
 */
public record AuthRequest(@NotBlank String clientId, @NotBlank String username, @NotBlank String password) {}
