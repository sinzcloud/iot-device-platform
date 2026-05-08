package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 设备影子实体。
 *
 * <p>desiredJson 保存云端期望状态，reportedJson 保存设备实际上报状态，便于设备离线后仍能缓存控制意图。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_device_shadow", indexes = @Index(name = "uk_shadow_sn", columnList = "sn", unique = true))
public class DeviceShadow {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 设备 SN。 */
    @Column(name = "sn", nullable = false, unique = true, length = 64)
    private String sn;

    /** 云端期望状态 JSON。 */
    @Lob
    @Column(name = "desired_json")
    private String desiredJson;

    /** 设备实际上报状态 JSON。 */
    @Lob
    @Column(name = "reported_json")
    private String reportedJson;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 更新时间。 */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** 插入前填充时间和默认 JSON。 */
    @PrePersist
    void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (desiredJson == null) {
            desiredJson = "{}";
        }
        if (reportedJson == null) {
            reportedJson = "{}";
        }
    }

    /** 更新前刷新时间。 */
    @PreUpdate
    void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
