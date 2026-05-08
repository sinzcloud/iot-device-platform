package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * OTA 灰度活动实体。
 *
 * <p>定义某个固件包按什么策略投放给哪些设备。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_ota_campaign")
public class OtaCampaign {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 固件包 ID。 */
    @Column(name = "package_id", nullable = false)
    private Long packageId;

    /** 产品标识。 */
    @Column(name = "product_key", nullable = false, length = 64)
    private String productKey;

    /** 活动名称。 */
    @Column(name = "name", length = 128)
    private String name;

    /** 灰度策略，HASH_PERCENT 或 ALL。 */
    @Column(name = "strategy", length = 32)
    private String strategy;

    /** 灰度百分比。 */
    @Column(name = "percentage")
    private Integer percentage;

    /** 逗号分隔的批次号。 */
    @Column(name = "batch_nos", length = 512)
    private String batchNos;

    /** 逗号分隔的地区。 */
    @Column(name = "regions", length = 512)
    private String regions;

    /** 逗号分隔的型号。 */
    @Column(name = "models", length = 512)
    private String models;

    /** 活动状态。 */
    @Column(name = "status", length = 32)
    private String status;

    /** 开始时间。 */
    @Column(name = "start_at")
    private LocalDateTime startAt;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 插入前填充默认值。 */
    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        if (strategy == null) {
            strategy = "HASH_PERCENT";
        }
        if (percentage == null) {
            percentage = 10;
        }
        if (status == null) {
            status = "RUNNING";
        }
    }
}
