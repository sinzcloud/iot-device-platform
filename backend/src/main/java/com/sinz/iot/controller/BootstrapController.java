package com.sinz.iot.controller;

import com.sinz.iot.dto.ApiResult;
import com.sinz.iot.dto.BootstrapConfigRequest;
import com.sinz.iot.service.BootstrapService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Bootstrap 动态服务发现接口。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/bootstrap")
public class BootstrapController {

    private final BootstrapService bootstrapService;

    /** 查询 Bootstrap 配置列表，供后台页面使用。 */
    @GetMapping("/configs")
    public ApiResult<?> list() {
        return ApiResult.ok(bootstrapService.list());
    }

    /** 保存 Bootstrap 配置。 */
    @PostMapping("/configs")
    public ApiResult<?> save(@RequestBody BootstrapConfigRequest request) {
        bootstrapService.save(request);
        return ApiResult.ok(true);
    }

    /** 设备启动时拉取真实 MQTT/API/OTA 地址。 */
    @GetMapping("/resolve")
    public ApiResult<?> resolve(@RequestParam String productKey,
                                @RequestParam(defaultValue = "prod") String env) {
        return ApiResult.ok(bootstrapService.resolve(productKey, env));
    }
}
