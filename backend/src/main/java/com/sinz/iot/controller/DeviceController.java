package com.sinz.iot.controller;

import com.sinz.iot.dto.*;
import com.sinz.iot.service.DeviceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 设备管理接口。
 *
 * <p>提供 PCBA 烧录、首次激活、MQTT 认证、上线心跳、绑定、黑名单、设备影子和设备列表接口。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService service;

    /** PCBA 烧录并进入出货白名单。 */
    @PostMapping("/pcba/burn")
    public ApiResult<?> pcbaBurn(@Valid @RequestBody PcbaBurnRequest request) {
        return ApiResult.ok(service.pcbaBurn(request));
    }

    /** 设备首次激活签名校验。 */
    @PostMapping("/activate")
    public ApiResult<?> activate(@Valid @RequestBody ActivateRequest request) {
        return ApiResult.ok(service.activate(request));
    }

    /** 后台手工登记测试设备。 */
    @PostMapping("/register")
    public ApiResult<?> register(@Valid @RequestBody RegisterDeviceRequest request) {
        return ApiResult.ok(service.register(request));
    }

    /** MQTT 设备认证。 */
    @PostMapping("/auth")
    public ApiResult<?> auth(@Valid @RequestBody AuthRequest request) {
        return ApiResult.ok(service.auth(request));
    }

    /** 设备上线。 */
    @PostMapping("/online")
    public ApiResult<?> online(@RequestBody HeartbeatRequest request) {
        return ApiResult.ok(service.online(request));
    }

    /** 设备心跳保活。 */
    @PostMapping("/heartbeat")
    public ApiResult<?> heartbeat(@RequestBody HeartbeatRequest request) {
        return ApiResult.ok(service.heartbeat(request));
    }

    /** 设备绑定用户。 */
    @PostMapping("/bind")
    public ApiResult<?> bind(@Valid @RequestBody BindRequest request) {
        return ApiResult.ok(service.bind(request));
    }

    /** 拉黑并吊销设备。 */
    @PostMapping("/blacklist")
    public ApiResult<?> blacklist(@Valid @RequestBody BlacklistRequest request) {
        return ApiResult.ok(service.blacklist(request));
    }

    /** 解除黑名单。 */
    @PostMapping("/unblacklist/{sn}")
    public ApiResult<?> unblacklist(@PathVariable String sn) {
        return ApiResult.ok(service.unblacklist(sn));
    }

    /** 更新设备影子。 */
    @PostMapping("/{sn}/shadow")
    public ApiResult<?> shadow(@PathVariable String sn, @RequestBody ShadowUpdateRequest request) {
        return ApiResult.ok(service.updateShadow(sn, request));
    }

    /** 查询设备列表。 */
    @GetMapping
    public ApiResult<?> list() {
        return ApiResult.ok(service.listDevices());
    }

    /** 查询设备审计日志。 */
    @GetMapping("/{sn}/audit")
    public ApiResult<?> audit(@PathVariable String sn) {
        return ApiResult.ok(service.auditLogs(sn));
    }

    /** 查询设备统计。 */
    @GetMapping("/dashboard")
    public ApiResult<?> dashboard() {
        return ApiResult.ok(service.dashboard());
    }
}
