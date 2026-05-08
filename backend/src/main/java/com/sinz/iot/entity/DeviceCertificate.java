package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 设备证书实体。
 *
 * <p>用于保存 PKI 签发的设备证书、证书序列号、吊销状态、芯片指纹和安全芯片类型。
 * 真实量产时，设备私钥应在安全芯片 SE/TPM 内生成并永不导出；本项目为了演示，会返回 PEM 私钥。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_device_cert", indexes = {
        @Index(name = "uk_device_cert_serial", columnList = "cert_serial", unique = true),
        @Index(name = "idx_device_cert_sn", columnList = "sn")
})
public class DeviceCertificate {

    /** 主键ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 设备SN。 */
    @Column(name = "sn", nullable = false, length = 64)
    private String sn;

    /** 设备芯片唯一ID，用于证书与硬件指纹绑定，防止克隆。 */
    @Column(name = "chip_id", nullable = false, length = 128)
    private String chipId;

    /** 安全芯片类型，例如 NONE/SE/TPM/ATECC608A。 */
    @Column(name = "secure_element_type", length = 64)
    private String secureElementType;

    /** X.509 证书序列号。 */
    @Column(name = "cert_serial", nullable = false, length = 128)
    private String certSerial;

    /** 证书主题，例如 CN=SN-WEB-0001,O=Sinz IoT。 */
    @Column(name = "subject", length = 512)
    private String subject;

    /** PEM 格式设备证书。 */
    @Lob
    @Column(name = "cert_pem", nullable = false, columnDefinition = "LONGTEXT")
    private String certPem;

    /** PEM 格式设备私钥，演示环境保存；生产环境不允许保存私钥。 */
    @Lob
    @Column(name = "private_key_pem", columnDefinition = "LONGTEXT")
    private String privateKeyPem;

    /** PEM 格式 CA 证书。 */
    @Lob
    @Column(name = "ca_cert_pem", columnDefinition = "LONGTEXT")
    private String caCertPem;

    /** 证书指纹 SHA256，用于审计和快速比对。 */
    @Column(name = "fingerprint_sha256", length = 128)
    private String fingerprintSha256;

    /** 是否吊销。 */
    @Column(name = "revoked")
    private Boolean revoked;

    /** 吊销原因。 */
    @Column(name = "revoke_reason", length = 512)
    private String revokeReason;

    /** 签发时间。 */
    @Column(name = "issued_at")
    private LocalDateTime issuedAt;

    /** 过期时间。 */
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    /** 吊销时间。 */
    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** 插入前填充默认值。 */
    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (issuedAt == null) {
            issuedAt = now;
        }
        if (revoked == null) {
            revoked = false;
        }
    }

    /** 更新前刷新更新时间。 */
    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
