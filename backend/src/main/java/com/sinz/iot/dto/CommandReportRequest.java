package com.sinz.iot.dto;

/** 设备上报命令执行结果请求。 */
public record CommandReportRequest(
        String commandId,
        String status,
        String resultMessage
) {
}
