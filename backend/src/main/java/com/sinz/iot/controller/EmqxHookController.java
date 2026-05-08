package com.sinz.iot.controller;

import com.sinz.iot.dto.AuthRequest;
import com.sinz.iot.dto.HeartbeatRequest;
import com.sinz.iot.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * EMQX WebHook / HTTP Auth 对接接口。
 *
 * <p>EMQX 可以把客户端认证、ACL、连接、断开事件转发到这些接口，后端据此完成设备准入和在线状态维护。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/iot/emqx")
public class EmqxHookController {

    private final DeviceService service;

    /**
     * EMQX HTTP 认证入口。
     *
     * @param body EMQX 转发的认证参数
     * @return allow/deny 结果
     */
    @PostMapping("/auth")
    public Map<String, Object> auth(@RequestBody Map<String, Object> body) {
        String clientId = String.valueOf(body.getOrDefault("clientid", body.getOrDefault("clientId", "")));
        String username = String.valueOf(body.getOrDefault("username", clientId));
        String password = String.valueOf(body.getOrDefault("password", ""));
        try {
            return Map.of(
                    "result", "allow",
                    "is_superuser", false,
                    "data", service.auth(new AuthRequest(clientId, username, password))
            );
        } catch (Exception e) {
            return Map.of("result", "deny", "message", e.getMessage());
        }
    }

    /**
     * EMQX ACL 校验入口。
     *
     * <p>演示规则：设备只能访问包含自己 SN 的 Topic。</p>
     */
    @PostMapping("/acl")
    public Map<String, Object> acl(@RequestBody Map<String, Object> body) {
        String clientId = String.valueOf(body.getOrDefault("clientid", ""));
        String username = String.valueOf(body.getOrDefault("username", clientId));
        String topic = String.valueOf(body.getOrDefault("topic", ""));
        boolean ownTopic = topic.contains("/" + username + "/") || topic.startsWith("device/" + username) || topic.startsWith("cloud/" + username);
        boolean publicTopic = topic.startsWith("$SYS/") || topic.startsWith("public/");
        return Map.of("result", ownTopic || publicTopic ? "allow" : "deny");
    }

    /** EMQX 客户端连接事件。 */
    @PostMapping("/connected")
    public Map<String, Object> connected(@RequestBody Map<String, Object> body) {
        String sn = String.valueOf(body.getOrDefault("clientid", ""));
        String ip = String.valueOf(body.getOrDefault("peerhost", ""));
        service.online(new HeartbeatRequest(sn, null, ip));
        return Map.of("result", "ok");
    }

    /** EMQX 客户端断开事件。 */
    @PostMapping("/disconnected")
    public Map<String, Object> disconnected(@RequestBody Map<String, Object> body) {
        return Map.of("result", "ok");
    }
}
