package com.sinz.iot.service;

import com.sinz.iot.dto.BootstrapConfigRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Bootstrap 动态接入配置服务。
 *
 * <p>设备 PCBA 里只烧录 bootstrap 地址，启动后通过该服务获取 MQTT、API、OTA 等真实地址。
 * 这样后续服务器迁移、灰度环境切换、灾备切换都不需要设备返厂。</p>
 */
@Service
@RequiredArgsConstructor
public class BootstrapService {

    private final JdbcTemplate jdbcTemplate;

    /** 查询所有 Bootstrap 配置。 */
    public List<Map<String, Object>> list() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_bootstrap_config ORDER BY id DESC");
    }

    /**
     * 根据设备或产品查询设备启动配置。
     *
     * @param productKey 产品标识
     * @param env 环境
     * @return 动态地址配置
     */
    public Map<String, Object> resolve(String productKey, String env) {
        String realEnv = env == null || env.isBlank() ? "prod" : env;
        return jdbcTemplate.queryForMap(
                "SELECT * FROM iot_bootstrap_config WHERE product_key = ? AND env = ? AND enabled = 1 LIMIT 1",
                productKey,
                realEnv
        );
    }

    /** 保存或更新 Bootstrap 配置。 */
    public void save(BootstrapConfigRequest request) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM iot_bootstrap_config WHERE product_key = ? AND env = ?",
                Integer.class,
                request.productKey(),
                request.env()
        );
        if (count != null && count > 0) {
            jdbcTemplate.update("""
                    UPDATE iot_bootstrap_config
                    SET mqtt_tcp_url = ?, mqtt_ws_url = ?, api_base_url = ?, ota_base_url = ?,
                        config_version = ?, backup_mqtt_tcp_url = ?, backup_api_base_url = ?,
                        enabled = ?, remark = ?
                    WHERE product_key = ? AND env = ?
                    """,
                    request.mqttTcpUrl(), request.mqttWsUrl(), request.apiBaseUrl(), request.otaBaseUrl(),
                    request.configVersion(), request.backupMqttTcpUrl(), request.backupApiBaseUrl(),
                    Boolean.TRUE.equals(request.enabled()), request.remark(), request.productKey(), request.env());
        } else {
            jdbcTemplate.update("""
                    INSERT INTO iot_bootstrap_config(product_key, env, mqtt_tcp_url, mqtt_ws_url, api_base_url,
                                                     ota_base_url, config_version, backup_mqtt_tcp_url,
                                                     backup_api_base_url, enabled, remark)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    request.productKey(), request.env(), request.mqttTcpUrl(), request.mqttWsUrl(),
                    request.apiBaseUrl(), request.otaBaseUrl(), request.configVersion(), request.backupMqttTcpUrl(),
                    request.backupApiBaseUrl(), Boolean.TRUE.equals(request.enabled()), request.remark());
        }
    }
}
