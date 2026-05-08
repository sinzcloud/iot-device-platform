package com.sinz.iot.controller;

import com.sinz.iot.dto.ApiResult;
import com.sinz.iot.dto.CertificateAuthRequest;
import com.sinz.iot.dto.IssueCertRequest;
import com.sinz.iot.dto.RevokeCertRequest;
import com.sinz.iot.service.PkiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * PKI / mTLS / 证书吊销 / 防克隆接口。
 *
 * <p>工厂端可调用签发证书，设备端可调用证书校验演示，运维端可吊销证书并查询 CRL。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/pki")
public class PkiController {

    private final PkiService service;

    /** 签发设备证书。 */
    @PostMapping("/issue")
    public ApiResult<?> issue(@Valid @RequestBody IssueCertRequest request) {
        return ApiResult.ok(service.issueDeviceCertificate(request));
    }

    /** 校验证书、chipId 和防克隆信息。 */
    @PostMapping("/verify")
    public ApiResult<?> verify(@Valid @RequestBody CertificateAuthRequest request) {
        return ApiResult.ok(service.verifyCertificate(request));
    }

    /** 吊销设备证书。 */
    @PostMapping("/revoke")
    public ApiResult<?> revoke(@Valid @RequestBody RevokeCertRequest request) {
        return ApiResult.ok(service.revokeCertificate(request));
    }

    /** 查询某台设备的证书列表。 */
    @GetMapping("/device/{sn}")
    public ApiResult<?> list(@PathVariable String sn) {
        return ApiResult.ok(service.listDeviceCertificates(sn));
    }

    /** 查询演示 CRL 吊销列表。 */
    @GetMapping("/crl")
    public ApiResult<?> crl() {
        return ApiResult.ok(service.crl());
    }

    /** 查询演示 Root CA 证书。 */
    @GetMapping("/ca")
    public ApiResult<?> ca() {
        return ApiResult.ok(service.ca());
    }
}
