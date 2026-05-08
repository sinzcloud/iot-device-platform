package com.sinz.iot.dto;

/** Bootstrap 动态接入配置保存请求。 */
public record BootstrapConfigRequest(
        String productKey,
        String env,
        String mqttTcpUrl,
        String mqttWsUrl,
        String apiBaseUrl,
        String otaBaseUrl,
        Integer configVersion,
        String backupMqttTcpUrl,
        String backupApiBaseUrl,
        Boolean enabled,
        String remark
) {
}
