package com.sinz.iot.dto;

/** 用户绑定设备请求。 */
public record DeviceBindRequest(String sn, Long userId, String bindRole) {
}
