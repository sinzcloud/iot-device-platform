package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 生产批次实体。
 *
 * <p>用于追踪哪一批 PCBA 已经烧录、出货以及后续 OTA 灰度范围。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_production_batch", indexes = @Index(name = "uk_batch_no", columnList = "batch_no", unique = true))
public class ProductionBatch {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 批次号。 */
    @Column(name = "batch_no", nullable = false, unique = true, length = 64)
    private String batchNo;

    /** 产品标识。 */
    @Column(name = "product_key", nullable = false, length = 64)
    private String productKey;

    /** 计划生产数量。 */
    @Column(name = "plan_count")
    private Integer planCount;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 插入前填充默认值。 */
    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        if (planCount == null) {
            planCount = 0;
        }
    }
}
