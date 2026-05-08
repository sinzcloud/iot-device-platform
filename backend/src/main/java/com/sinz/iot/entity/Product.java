package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * 产品实体。
 *
 * <p>用于区分不同硬件产品线，例如学习机、摄像头、路由器等。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_product", indexes = @Index(name = "uk_product_key", columnList = "product_key", unique = true))
public class Product {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 产品唯一标识。 */
    @Column(name = "product_key", nullable = false, unique = true, length = 64)
    private String productKey;

    /** 产品名称。 */
    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    /** 默认型号。 */
    @Column(name = "model", length = 64)
    private String model;

    /** 创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 插入前填充时间。 */
    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
