package com.sinz.iot.dto;

/** 云端创建设备命令请求。 */
public record CommandCreateRequest(
        String sn,
        String commandType,
        String payload,
        Integer qos,
        Integer expireSeconds
) {
}
