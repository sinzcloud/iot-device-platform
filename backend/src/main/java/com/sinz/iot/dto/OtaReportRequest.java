package com.sinz.iot.dto;

import jakarta.validation.constraints.*;

/**
 * OTA 进度上报请求。设备下载、校验、安装、成功、失败都会上报状态。
 */
public record OtaReportRequest(String sn, Long taskId, String status, Integer progress, String message) {}
