package com.sinz.iot.service;

import com.sinz.iot.dto.CommandCreateRequest;
import com.sinz.iot.dto.CommandReportRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 设备命令下发服务。
 *
 * <p>云端先写入命令表，真实生产环境可同时发布 MQTT Topic：
 * cloud/{sn}/command。设备收到后上报 ACK 和执行结果。</p>
 */
@Service
@RequiredArgsConstructor
public class CommandService {

    private final JdbcTemplate jdbcTemplate;

    /** 创建待下发命令。 */
    public Map<String, Object> create(CommandCreateRequest request) {
        String commandId = "cmd-" + UUID.randomUUID();
        int expireSeconds = request.expireSeconds() == null ? 300 : request.expireSeconds();
        jdbcTemplate.update("""
                INSERT INTO iot_device_command(command_id, sn, command_type, payload, qos, status, expired_at)
                VALUES (?, ?, ?, ?, ?, 'PENDING', ?)
                """,
                commandId,
                request.sn(),
                request.commandType(),
                request.payload(),
                request.qos() == null ? 1 : request.qos(),
                LocalDateTime.now().plusSeconds(expireSeconds));
        return findByCommandId(commandId);
    }

    /** 查询指定设备的待处理命令，网页模拟器和硬件模拟器都会调用该接口。 */
    public List<Map<String, Object>> pending(String sn) {
        return jdbcTemplate.queryForList("""
                SELECT * FROM iot_device_command
                WHERE sn = ? AND status IN ('PENDING', 'SENT') AND (expired_at IS NULL OR expired_at > NOW())
                ORDER BY id ASC
                """, sn);
    }

    /** 标记命令已经通过 MQTT 或轮询方式发送给设备。 */
    public void markSent(String commandId) {
        jdbcTemplate.update(
                "UPDATE iot_device_command SET status = 'SENT', sent_at = NOW() WHERE command_id = ? AND status = 'PENDING'",
                commandId
        );
    }

    /** 设备上报 ACK、成功或失败。 */
    public Map<String, Object> report(CommandReportRequest request) {
        String status = request.status() == null ? "ACKED" : request.status();
        if ("ACKED".equals(status)) {
            jdbcTemplate.update("""
                    UPDATE iot_device_command
                    SET status = 'ACKED', acked_at = NOW(), result_message = ?
                    WHERE command_id = ?
                    """, request.resultMessage(), request.commandId());
        } else {
            jdbcTemplate.update("""
                    UPDATE iot_device_command
                    SET status = ?, finished_at = NOW(), result_message = ?
                    WHERE command_id = ?
                    """, status, request.resultMessage(), request.commandId());
        }
        return findByCommandId(request.commandId());
    }

    /** 查询全部命令。 */
    public List<Map<String, Object>> list() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_device_command ORDER BY id DESC");
    }

    private Map<String, Object> findByCommandId(String commandId) {
        return jdbcTemplate.queryForMap("SELECT * FROM iot_device_command WHERE command_id = ?", commandId);
    }
}
