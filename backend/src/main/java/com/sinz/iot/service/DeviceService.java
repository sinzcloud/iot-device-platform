package com.sinz.iot.service;

import com.sinz.iot.dto.*;
import com.sinz.iot.entity.*;
import com.sinz.iot.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 设备核心业务服务。
 *
 * <p>负责 PCBA 烧录、一机一密生成、首次激活签名校验、MQTT 认证、设备上线心跳、
 * 设备绑定、黑名单吊销、设备影子更新和离线检测。</p>
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceRepository deviceRepo;
    private final DeviceShadowRepository shadowRepo;
    private final StringRedisTemplate redis;
    private final ProductRepository productRepo;
    private final ProductionBatchRepository batchRepo;
    private final DeviceAuditLogRepository auditRepo;
    private final DeviceCertificateRepository certRepo;
    private final JdbcTemplate jdbcTemplate;

    /** 心跳超时时间，超过该时间 Redis Key 失效后会被定时任务标记离线。 */
    @Value("${app.device.heartbeat-timeout-seconds:90}")
    private long timeout;

    /** 激活 Token 前缀，仅用于演示，生产环境建议使用 JWT 或短期凭证。 */
    @Value("${app.device.token-prefix:dev-token-}")
    private String tokenPrefix;

    /**
     * 计算 SHA-256 哈希。
     *
     * @param text 原始文本
     * @return 64 位十六进制哈希
     */
    private String sha256(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败", e);
        }
    }

    /**
     * 基于产品、SN 和芯片 ID 生成一机一密。
     *
     * <p>真实量产中建议由安全生产系统或 HSM 生成密钥，后端只保存密文或哈希。</p>
     *
     * @param productKey 产品标识
     * @param sn         设备 SN
     * @param chipId     芯片唯一 ID
     * @return 32 位 DeviceSecret
     */
    private String makeSecret(String productKey, String sn, String chipId) {
        return sha256(productKey + ":" + sn + ":" + chipId).substring(0, 32);
    }

    /**
     * 写入设备审计日志。
     *
     * @param sn     设备 SN
     * @param action 操作类型
     * @param result 操作结果
     * @param detail 明细说明
     */
    private void audit(String sn, String action, String result, String detail) {
        auditRepo.save(DeviceAuditLog.builder()
                .sn(sn)
                .action(action)
                .result(result)
                .detail(detail)
                .operator("system")
                .build());
    }

    /**
     * PCBA 烧录并进入出货白名单。
     *
     * <p>该方法模拟工厂烧录：写入 SN、MAC、ChipId，生成一机一密 DeviceSecret，
     * 并把设备状态设置为 WHITELISTED。</p>
     *
     * @param request PCBA 烧录请求
     * @return 保存后的设备
     */
    @Transactional
    public Device pcbaBurn(PcbaBurnRequest request) {
        productRepo.findByProductKey(request.productKey()).orElseGet(() -> productRepo.save(Product.builder()
                .productKey(request.productKey())
                .productName(request.productKey())
                .model(request.model())
                .build()));

        batchRepo.findByBatchNo(request.batchNo()).orElseGet(() -> batchRepo.save(ProductionBatch.builder()
                .batchNo(request.batchNo())
                .productKey(request.productKey())
                .planCount(1000)
                .build()));

        String secret = makeSecret(request.productKey(), request.sn(), request.chipId());
        Device device = deviceRepo.findBySn(request.sn()).orElseGet(Device::new);
        device.setSn(request.sn());
        device.setProductKey(request.productKey());
        device.setDeviceName(request.sn());
        device.setDeviceSecret(secret);
        device.setSecretHash(sha256(secret));
        device.setMac(request.mac());
        device.setChipId(request.chipId());
        device.setBatchNo(request.batchNo());
        device.setModel(request.model());
        device.setRegion(request.region());
        device.setWhitelisted(true);
        device.setStatus(DeviceStatus.WHITELISTED);
        device.setManufacturedAt(LocalDateTime.now());

        Device saved = deviceRepo.save(device);
        jdbcTemplate.update("""
                INSERT INTO device_factory(product_key, sn, device_name, device_secret, secret_hash, mac, chip_id,
                                           batch_no, model, region, firmware_version, whitelist_status, burned_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'WHITELISTED', NOW())
                ON DUPLICATE KEY UPDATE device_secret = VALUES(device_secret), secret_hash = VALUES(secret_hash),
                    mac = VALUES(mac), chip_id = VALUES(chip_id), batch_no = VALUES(batch_no), model = VALUES(model),
                    region = VALUES(region), whitelist_status = 'WHITELISTED', updated_at = NOW()
                """,
                request.productKey(), request.sn(), request.sn(), secret, sha256(secret), request.mac(), request.chipId(),
                request.batchNo(), request.model(), request.region(), device.getFirmwareVersion());
        createShadowIfAbsent(request.sn());
        audit(request.sn(), "PCBA_BURN", "OK", "PCBA 烧录完成并进入出货白名单");
        return saved;
    }

    /**
     * 手工登记测试设备。
     *
     * @param request 设备登记请求
     * @return 保存后的设备
     */
    @Transactional
    public Device register(RegisterDeviceRequest request) {
        String deviceSecret = request.deviceSecret();

        Device device = deviceRepo.findBySn(request.sn()).orElseGet(Device::new);
        device.setSn(request.sn());
        device.setProductKey(request.productKey());
        device.setDeviceName(request.deviceName());
        device.setDeviceSecret(deviceSecret);
        device.setSecretHash(sha256(deviceSecret));
        device.setFirmwareVersion(request.firmwareVersion());
        device.setMac(request.mac());
        device.setChipId(request.chipId());
        device.setBatchNo(request.batchNo());
        device.setModel(request.model());
        device.setRegion(request.region());
        device.setWhitelisted(true);
        device.setStatus(DeviceStatus.WHITELISTED);

        Device saved = deviceRepo.save(device);
        jdbcTemplate.update("""
                INSERT INTO device_factory(product_key, sn, device_name, device_secret, secret_hash, mac, chip_id,
                                           batch_no, model, region, firmware_version, whitelist_status, burned_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'WHITELISTED', NOW())
                ON DUPLICATE KEY UPDATE device_name = VALUES(device_name), device_secret = VALUES(device_secret),
                    secret_hash = VALUES(secret_hash), mac = VALUES(mac), chip_id = VALUES(chip_id),
                    batch_no = VALUES(batch_no), model = VALUES(model), region = VALUES(region),
                    firmware_version = VALUES(firmware_version), whitelist_status = 'WHITELISTED', updated_at = NOW()
                """,
                request.productKey(), request.sn(), request.deviceName(), deviceSecret, sha256(deviceSecret),
                request.mac(), request.chipId(), request.batchNo(), request.model(), request.region(),
                request.firmwareVersion());
        createShadowIfAbsent(request.sn());
        audit(request.sn(), "REGISTER_WHITELIST", "OK", "后台手工导入白名单");
        return saved;
    }

    /**
     * 首次激活签名校验。
     *
     * <p>签名公式：SHA256(sn + ':' + deviceSecret + ':' + chipId).substring(0, 16)。
     * 设备只有知道自己的 DeviceSecret 和 ChipId 才能生成正确签名。</p>
     *
     * @param request 激活请求
     * @return 激活 Token 和允许订阅/发布的 Topic 示例
     */
    @Transactional
    public Map<String, Object> activate(ActivateRequest request) {
        Device device = deviceRepo.findBySn(request.sn())
                .orElseThrow(() -> new IllegalArgumentException("设备未进入出货白名单"));

        if (Boolean.TRUE.equals(device.getBlacklisted()) || device.getStatus() == DeviceStatus.BLACKLISTED) {
            throw new IllegalArgumentException("设备已被拉黑，禁止激活");
        }
        if (!Objects.equals(device.getProductKey(), request.productKey())) {
            throw new IllegalArgumentException("ProductKey 不匹配");
        }

        String expected = sha256(request.sn() + ":" + device.getDeviceSecret() + ":" + request.chipId()).substring(0, 16);
        if (!Objects.equals(expected, request.signature())) {
            audit(request.sn(), "ACTIVATE", "FAIL", "激活签名错误，疑似克隆设备");
            throw new IllegalArgumentException("激活签名错误，疑似克隆设备");
        }

        device.setActivated(true);
        device.setStatus(DeviceStatus.ACTIVATED);
        device.setDeviceName(request.deviceName());
        device.setFirmwareVersion(request.firmwareVersion());
        device.setMac(request.mac());
        device.setChipId(request.chipId());
        device.setLastIp(request.ip());
        if (device.getFirstActivatedAt() == null) {
            device.setFirstActivatedAt(LocalDateTime.now());
        }

        String token = tokenPrefix + request.sn() + "-" + UUID.randomUUID();
        device.setActivationToken(token);
        redis.opsForValue().set("device:token:" + request.sn(), token, 24, TimeUnit.HOURS);
        deviceRepo.save(device);
        audit(request.sn(), "ACTIVATE", "OK", "首次激活成功");

        return Map.of(
                "sn", request.sn(),
                "token", token,
                "expectedSignature", expected,
                "topics", topics(device)
        );
    }

    /**
     * MQTT 认证。
     *
     * <p>EMQX HTTP Auth 会调用此方法；真实项目中建议 password 使用 HMAC(timestamp) 而不是明文。</p>
     *
     * @param request 认证请求
     * @return 认证结果和 Topic 权限
     */
    public Map<String, Object> auth(AuthRequest request) {
        String sn = request.clientId();
        Device device = deviceRepo.findBySn(sn)
                .orElseThrow(() -> new IllegalArgumentException("设备不存在或未入白名单"));

        if (!Boolean.TRUE.equals(device.getWhitelisted())) {
            throw new IllegalArgumentException("设备未进入出货白名单");
        }
        if (Boolean.TRUE.equals(device.getBlacklisted())
                || device.getStatus() == DeviceStatus.BLACKLISTED
                || device.getStatus() == DeviceStatus.DISABLED) {
            throw new IllegalArgumentException("设备已禁用或拉黑");
        }
        boolean mtlsAuthenticated = "MTLS_CERT_AUTH".equals(request.password())
                && certRepo.findTopBySnOrderByIdDesc(sn)
                .filter(cert -> !Boolean.TRUE.equals(cert.getRevoked()))
                .isPresent();
        boolean passwordMatched = Objects.equals(device.getDeviceSecret(), request.password())
                || Objects.equals(device.getSecretHash(), request.password())
                || mtlsAuthenticated;
        if (!passwordMatched) {
            audit(sn, "AUTH", "FAIL", "设备密钥、密钥哈希或mTLS证书认证失败");
            throw new IllegalArgumentException("设备密钥、密钥哈希或mTLS证书认证失败");
        }

        String token = tokenPrefix + sn + "-" + UUID.randomUUID();
        redis.opsForValue().set("device:token:" + sn, token, 24, TimeUnit.HOURS);
        audit(sn, "AUTH", "OK", "MQTT 认证成功");
        return Map.of("allow", true, "sn", sn, "token", token, "topics", topics(device));
    }

    /**
     * 标记设备上线。
     *
     * @param request 心跳请求
     * @return 更新后的设备
     */
    @Transactional
    public Device online(HeartbeatRequest request) {
        Device device = findAvailableDevice(request.sn());
        device.setStatus(DeviceStatus.ONLINE);
        device.setActivated(true);
        if (device.getFirstActivatedAt() == null) {
            device.setFirstActivatedAt(LocalDateTime.now());
        }
        device.setLastOnlineAt(LocalDateTime.now());
        refreshHeartbeat(device, request);
        audit(request.sn(), "ONLINE", "OK", "设备上线");
        return deviceRepo.save(device);
    }

    /**
     * 设备心跳保活。
     *
     * @param request 心跳请求
     * @return 更新后的设备
     */
    @Transactional
    public Device heartbeat(HeartbeatRequest request) {
        Device device = findAvailableDevice(request.sn());
        device.setStatus(DeviceStatus.ONLINE);
        refreshHeartbeat(device, request);
        return deviceRepo.save(device);
    }

    /**
     * 绑定用户或家长账号。
     *
     * @param request 绑定请求
     * @return 更新后的设备
     */
    @Transactional
    public Device bind(BindRequest request) {
        Device device = deviceRepo.findBySn(request.sn()).orElseThrow();
        device.setUserId(request.userId());
        audit(request.sn(), "BIND_USER", "OK", "绑定用户 userId=" + request.userId());
        return deviceRepo.save(device);
    }

    /**
     * 拉黑并吊销设备凭证。
     *
     * @param request 拉黑请求
     * @return 更新后的设备
     */
    @Transactional
    public Device blacklist(BlacklistRequest request) {
        Device device = deviceRepo.findBySn(request.sn()).orElseThrow();
        device.setBlacklisted(true);
        device.setStatus(DeviceStatus.BLACKLISTED);
        device.setDisabledAt(LocalDateTime.now());
        redis.delete("device:token:" + request.sn());
        redis.delete("device:online:" + request.sn());
        jdbcTemplate.update("""
                INSERT INTO device_blacklist(sn, device_name, reason, revoke_type, operator)
                VALUES (?, ?, ?, 'BLACKLIST', 'admin')
                ON DUPLICATE KEY UPDATE reason = VALUES(reason), revoke_type = 'BLACKLIST', operator = 'admin', created_at = NOW()
                """, request.sn(), device.getDeviceName(), request.reason());
        audit(request.sn(), "BLACKLIST", "OK", request.reason());
        return deviceRepo.save(device);
    }

    /**
     * 解除设备黑名单。
     *
     * @param sn 设备 SN
     * @return 更新后的设备
     */
    @Transactional
    public Device unblacklist(String sn) {
        Device device = deviceRepo.findBySn(sn).orElseThrow();
        device.setBlacklisted(false);
        device.setStatus(Boolean.TRUE.equals(device.getActivated()) ? DeviceStatus.OFFLINE : DeviceStatus.WHITELISTED);
        audit(sn, "UNBLACKLIST", "OK", "解除黑名单");
        return deviceRepo.save(device);
    }

    /**
     * 更新设备影子。
     *
     * @param sn      设备 SN
     * @param request 影子更新请求
     * @return 更新后的设备影子
     */
    @Transactional
    public DeviceShadow updateShadow(String sn, ShadowUpdateRequest request) {
        DeviceShadow shadow = shadowRepo.findBySn(sn).orElseGet(() -> DeviceShadow.builder()
                .sn(sn)
                .desiredJson("{}")
                .reportedJson("{}")
                .build());
        if (request.desiredJson() != null) {
            shadow.setDesiredJson(request.desiredJson());
        }
        if (request.reportedJson() != null) {
            shadow.setReportedJson(request.reportedJson());
        }
        audit(sn, "SHADOW_UPDATE", "OK", "更新设备影子");
        return shadowRepo.save(shadow);
    }

    /** 查询所有设备。 */
    public List<Device> listDevices() {
        return deviceRepo.findAll();
    }

    /** 查询设备审计日志。 */
    public List<DeviceAuditLog> auditLogs(String sn) {
        return auditRepo.findTop50BySnOrderByIdDesc(sn);
    }

    /** 查询首页统计。 */
    public Map<String, Object> dashboard() {
        return Map.of(
                "total", deviceRepo.count(),
                "online", deviceRepo.countByStatus(DeviceStatus.ONLINE),
                "offline", deviceRepo.countByStatus(DeviceStatus.OFFLINE),
                "whitelisted", deviceRepo.countByStatus(DeviceStatus.WHITELISTED),
                "activated", deviceRepo.countByStatus(DeviceStatus.ACTIVATED),
                "blacklisted", deviceRepo.countByStatus(DeviceStatus.BLACKLISTED),
                "disabled", deviceRepo.countByStatus(DeviceStatus.DISABLED)
        );
    }

    /**
     * 定时扫描心跳超时设备并标记离线。
     */
    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void markOffline() {
        deviceRepo.findAll().forEach(device -> {
            Boolean alive = redis.hasKey("device:online:" + device.getSn());
            if (device.getStatus() == DeviceStatus.ONLINE && Boolean.FALSE.equals(alive)) {
                device.setStatus(DeviceStatus.OFFLINE);
                deviceRepo.save(device);
                audit(device.getSn(), "OFFLINE_TIMEOUT", "OK", "心跳 TTL 过期，自动标记离线");
            }
        });
    }

    /** 创建默认设备影子。 */
    private void createShadowIfAbsent(String sn) {
        shadowRepo.findBySn(sn).orElseGet(() -> shadowRepo.save(DeviceShadow.builder()
                .sn(sn)
                .desiredJson("{}")
                .reportedJson("{}")
                .build()));
    }

    /** 生成设备 Topic 权限示例。 */
    private List<String> topics(Device device) {
        return List.of(
                "/sys/" + device.getProductKey() + "/" + device.getSn() + "/up/#",
                "/sys/" + device.getProductKey() + "/" + device.getSn() + "/down/#",
                "/ota/" + device.getProductKey() + "/" + device.getSn() + "/#"
        );
    }

    /** 查询可用设备并校验黑名单。 */
    private Device findAvailableDevice(String sn) {
        Device device = deviceRepo.findBySn(sn).orElseThrow(() -> new IllegalArgumentException("设备不存在"));
        if (Boolean.TRUE.equals(device.getBlacklisted())) {
            throw new IllegalArgumentException("设备已拉黑");
        }
        return device;
    }

    /** 刷新心跳时间、IP 和 Redis 在线 Key。 */
    private void refreshHeartbeat(Device device, HeartbeatRequest request) {
        device.setLastHeartbeatAt(LocalDateTime.now());
        device.setLastIp(request.ip());
        if (request.firmwareVersion() != null) {
            device.setFirmwareVersion(request.firmwareVersion());
        }
        redis.opsForValue().set("device:online:" + request.sn(), "1", timeout, TimeUnit.SECONDS);
    }
}
