package com.sinz.iot.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * OTA 单设备任务实体。
 *
 * <p>每台命中灰度策略的设备都会生成一条任务，设备通过 check 接口拉取任务并不断上报状态机进度。</p>
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "iot_ota_task", indexes = @Index(name = "idx_ota_task_sn", columnList = "sn"))
public class OtaTask {

    /** 主键 ID。 */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 灰度活动 ID。 */
    @Column(name = "campaign_id")
    private Long campaignId;

    /** 固件包 ID。 */
    @Column(name = "package_id", nullable = false)
    private Long packageId;

    /** 设备 SN。 */
    @Column(name = "sn", nullable = false, length = 64)
    private String sn;

    /** OTA 状态机状态。 */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TaskStatus status;

    /** 升级进度，0 到 100。 */
    @Column(name = "progress")
    private Integer progress;

    /** 设备上报的消息或失败原因。 */
    @Column(name = "message", length = 512)
    private String message;

    /** 任务创建时间。 */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** 任务开始时间。 */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** 任务完成时间。 */
    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    /** 插入前设置默认值。 */
    @PrePersist
    void prePersist() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = TaskStatus.PENDING;
        }
        if (progress == null) {
            progress = 0;
        }
    }
}
