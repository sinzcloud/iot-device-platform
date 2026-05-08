package com.sinz.iot.dto;

/** 创建用户账号请求。 */
public record UserCreateRequest(String username, String nickname, String phone, String role) {
}
