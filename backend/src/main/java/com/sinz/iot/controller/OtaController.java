package com.sinz.iot.controller;

import com.sinz.iot.dto.*;
import com.sinz.iot.service.OtaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * OTA 升级接口。
 *
 * <p>包含固件包管理、灰度活动、设备检查升级、状态上报、回滚和统计接口。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/ota")
public class OtaController {

    private final OtaService service;

    /** 创建固件包。 */
    @PostMapping("/packages")
    public ApiResult<?> create(@Valid @RequestBody OtaPackageRequest request) {
        return ApiResult.ok(service.create(request));
    }

    /** 查询固件包列表。 */
    @GetMapping("/packages")
    public ApiResult<?> packages() {
        return ApiResult.ok(service.listPackages());
    }

    /** 指定设备灰度。 */
    @PostMapping("/gray")
    public ApiResult<?> gray(@Valid @RequestBody OtaGrayRequest request) {
        return ApiResult.ok(service.gray(request));
    }

    /** 创建灰度活动。 */
    @PostMapping("/campaigns")
    public ApiResult<?> campaign(@Valid @RequestBody OtaCampaignRequest request) {
        return ApiResult.ok(service.createCampaign(request));
    }

    /** 查询灰度活动列表。 */
    @GetMapping("/campaigns")
    public ApiResult<?> campaigns() {
        return ApiResult.ok(service.listCampaigns());
    }

    /** 发布固件包。 */
    @PostMapping("/publish/{id}")
    public ApiResult<?> publish(@PathVariable Long id) {
        return ApiResult.ok(service.publish(id));
    }

    /** 回滚固件包。 */
    @PostMapping("/rollback/{id}")
    public ApiResult<?> rollback(@PathVariable Long id) {
        return ApiResult.ok(service.rollback(id));
    }

    /** 设备检查是否有升级任务。 */
    @GetMapping("/check/{sn}")
    public ApiResult<?> check(@PathVariable String sn) {
        return ApiResult.ok(service.check(sn).orElse(null));
    }

    /** 设备上报 OTA 状态机。 */
    @PostMapping("/report")
    public ApiResult<?> report(@RequestBody OtaReportRequest request) {
        return ApiResult.ok(service.report(request));
    }

    /** 根据固件内容生成 SHA256 和签名。 */
    @PostMapping("/firmware/sign")
    public ApiResult<?> signFirmware(@RequestBody java.util.Map<String, String> body) {
        return ApiResult.ok(service.signFirmware(body.get("firmwareText")));
    }

    /** 校验固件 SHA256 和签名。 */
    @PostMapping("/firmware/verify")
    public ApiResult<?> verifyFirmware(@RequestBody java.util.Map<String, String> body) {
        return ApiResult.ok(service.verifyFirmware(body.get("firmwareText"), body.get("sha256"), body.get("signature")));
    }

    /** 查询 OTA 任务列表。 */
    @GetMapping("/tasks")
    public ApiResult<?> tasks() {
        return ApiResult.ok(service.listTasks());
    }

    /** 查询 OTA 统计。 */
    @GetMapping("/stats")
    public ApiResult<?> stats() {
        return ApiResult.ok(service.stats());
    }
}
