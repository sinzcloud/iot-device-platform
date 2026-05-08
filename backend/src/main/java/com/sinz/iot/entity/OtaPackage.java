package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * OTA 固件包实体。
 *
 * <p>固件包包含版本、下载地址、哈希、签名和回滚版本，是 OTA 发布的基础对象。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_ota_package")
public class OtaPackage {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 产品标识。 */
    @Column(name = "product_key", nullable = false, length = 64)
    private String productKey;

    /** 固件版本号。 */
    @Column(name = "version", nullable = false, length = 64)
    private String version;

    /** 适配型号。 */
    @Column(name = "model", length = 64)
    private String model;

    /** 固件下载地址。 */
    @Column(name = "url", nullable = false, length = 512)
    private String url;

    /** 固件 SHA256，用于完整性校验。 */
    @Column(name = "sha256", nullable = false, length = 128)
    private String sha256;

    /** 固件签名，用于防篡改校验。 */
    @Column(name = "signature", nullable = false, length = 512)
    private String signature;

    /** 签名算法，例如 RSA-SHA256。 */
    @Column(name = "signature_alg", length = 64)
    private String signatureAlg;

    /** 允许升级的最低版本。 */
    @Column(name = "min_version", length = 64)
    private String minVersion;

    /** 失败回滚版本。 */
    @Column(name = "rollback_version", length = 64)
    private String rollbackVersion;

    /** 固件大小，单位字节。 */
    @Column(name = "size_bytes")
    private Long sizeBytes;

    /** 升级说明。 */
    @Lob
    @Column(name = "changelog")
    private String changelog;

    /** 是否强制升级。 */
    @Column(name = "force_upgrade")
    private Boolean forceUpgrade;

    /** 发布状态。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private OtaStatus status;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** 插入前设置默认状态和时间。 */
    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) {
            status = OtaStatus.DRAFT;
        }
        if (forceUpgrade == null) {
            forceUpgrade = false;
        }
    }

    /** 更新前刷新时间。 */
    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
