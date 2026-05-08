package com.sinz.iot.controller;

import com.sinz.iot.dto.*;
import com.sinz.iot.service.DeviceService;
import com.sinz.iot.service.OtaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 演示数据接口。
 *
 * <p>用于一键初始化 PCBA、白名单、设备上线和 OTA 灰度数据，方便前端演示。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mock")
public class MockController {

    private final DeviceService device;
    private final OtaService ota;

    /**
     * 初始化演示数据。
     *
     * @return 初始化结果
     */
    @PostMapping("/seed")
    public ApiResult<?> seed() {
        device.pcbaBurn(new PcbaBurnRequest("learn-box", "BATCH-202605", "SN100001", "00:11:22:33:44:01", "CHIP100001", "LB-A1", "CN"));
        device.pcbaBurn(new PcbaBurnRequest("learn-box", "BATCH-202605", "SN100002", "00:11:22:33:44:02", "CHIP100002", "LB-A1", "CN"));
        device.register(new RegisterDeviceRequest("SN100003", "learn-box", "学习机-003", "secret100003", "1.0.0", "00:11:22:33:44:03", "CHIP100003", "BATCH-202605", "LB-A1", "JP"));
        device.online(new HeartbeatRequest("SN100001", "1.0.0", "127.0.0.1"));

        var pkg = ota.create(new OtaPackageRequest(
                "learn-box",
                "1.1.0",
                "https://example.com/fw/learn-box-1.1.0.bin",
                "demo-sha256",
                "demo-signature",
                "RSA-SHA256",
                "LB-A1",
                "1.0.0",
                "1.0.0",
                1024L,
                "修复心跳稳定性，增强 OTA 回滚能力",
                false
        ));
        ota.gray(new OtaGrayRequest(pkg.getId(), List.of("SN100001")));
        ota.createCampaign(new OtaCampaignRequest(pkg.getId(), "learn-box", "首批 10% 灰度", "HASH_PERCENT", 10, "BATCH-202605", "CN", "LB-A1"));
        return ApiResult.ok("seed ok");
    }
}
