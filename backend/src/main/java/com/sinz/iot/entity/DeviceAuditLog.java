package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 设备审计日志实体。
 *
 * <p>记录 PCBA、激活、认证、绑定、拉黑、OTA 等关键操作，便于线上排查和安全审计。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_device_audit_log", indexes = @Index(name = "idx_audit_sn", columnList = "sn"))
public class DeviceAuditLog {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 设备 SN。 */
    @Column(name = "sn", length = 64)
    private String sn;

    /** 操作类型。 */
    @Column(name = "action", length = 64)
    private String action;

    /** 操作结果。 */
    @Column(name = "result", length = 32)
    private String result;

    /** 详细内容。 */
    @Column(name = "detail", length = 1024)
    private String detail;

    /** 操作人或系统来源。 */
    @Column(name = "operator", length = 64)
    private String operator;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 插入前填充时间。 */
    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
