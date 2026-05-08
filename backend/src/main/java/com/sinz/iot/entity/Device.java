package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 设备主表实体。
 *
 * <p>保存一台硬件设备从 PCBA 烧录、出货白名单、首次激活、日常上线到拉黑吊销的完整身份信息。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "iot_device",
        indexes = {
                @Index(name = "uk_iot_device_sn", columnList = "sn", unique = true),
                @Index(name = "idx_iot_device_product_key", columnList = "product_key"),
                @Index(name = "idx_iot_device_batch_no", columnList = "batch_no")
        }
)
public class Device {

    /** 数据库主键。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 设备唯一序列号，通常来自生产系统或烧录工具。 */
    @Column(name = "sn", nullable = false, unique = true, length = 64)
    private String sn;

    /** 产品标识，同一类硬件使用同一个 ProductKey。 */
    @Column(name = "product_key", nullable = false, length = 64)
    private String productKey;

    /** 设备展示名称，也可作为 MQTT username。 */
    @Column(name = "device_name", nullable = false, length = 64)
    private String deviceName;

    /** 一机一密，真实生产建议只保存加密密文或不落库明文。 */
    @Column(name = "device_secret", nullable = false, length = 128)
    private String deviceSecret;

    /** DeviceSecret 的哈希值，用于审计或避免明文比对扩散。 */
    @Column(name = "secret_hash", length = 64)
    private String secretHash;

    /** 网卡 MAC 地址。 */
    @Column(name = "mac", length = 64)
    private String mac;

    /** 芯片唯一 ID，用于防克隆校验。 */
    @Column(name = "chip_id", length = 64)
    private String chipId;

    /** 生产批次号。 */
    @Column(name = "batch_no", length = 64)
    private String batchNo;

    /** 设备型号。 */
    @Column(name = "model", length = 64)
    private String model;

    /** 销售或部署地区。 */
    @Column(name = "region", length = 64)
    private String region;

    /** 当前固件版本。 */
    @Column(name = "firmware_version", length = 64)
    private String firmwareVersion;

    /** 目标升级版本。 */
    @Column(name = "target_firmware_version", length = 64)
    private String targetFirmwareVersion;

    /** 设备当前生命周期状态。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeviceStatus status;

    /** 是否在出货白名单中。 */
    @Column(name = "whitelisted")
    private Boolean whitelisted;

    /** 是否已完成首次激活。 */
    @Column(name = "activated")
    private Boolean activated;

    /** 是否被拉黑。 */
    @Column(name = "blacklisted")
    private Boolean blacklisted;

    /** 绑定的用户或家长账号 ID。 */
    @Column(name = "user_id")
    private Long userId;

    /** 激活后下发的临时 Token。 */
    @Column(name = "activation_token", length = 128)
    private String activationToken;

    /** 最近一次连接 IP。 */
    @Column(name = "last_ip", length = 128)
    private String lastIp;

    /** 生产烧录时间。 */
    @Column(name = "manufactured_at")
    private LocalDateTime manufacturedAt;

    /** 出货时间。 */
    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    /** 首次激活时间。 */
    @Column(name = "first_activated_at")
    private LocalDateTime firstActivatedAt;

    /** 最近上线时间。 */
    @Column(name = "last_online_at")
    private LocalDateTime lastOnlineAt;

    /** 最近心跳时间。 */
    @Column(name = "last_heartbeat_at")
    private LocalDateTime lastHeartbeatAt;

    /** 禁用或拉黑时间。 */
    @Column(name = "disabled_at")
    private LocalDateTime disabledAt;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * 插入前填充默认值。
     */
    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = DeviceStatus.NEW;
        }
        if (activated == null) {
            activated = false;
        }
        if (whitelisted == null) {
            whitelisted = false;
        }
        if (blacklisted == null) {
            blacklisted = false;
        }
    }

    /**
     * 更新前刷新更新时间。
     */
    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
