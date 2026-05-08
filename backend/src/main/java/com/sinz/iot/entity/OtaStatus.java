package com.sinz.iot.entity;

/**
 * OTA 固件包发布状态。
 */
public enum OtaStatus {
    /** 草稿，尚未发布。 */
    DRAFT,
    /** 灰度发布中。 */
    GRAY,
    /** 全量发布。 */
    PUBLISHED,
    /** 暂停发布。 */
    PAUSED,
    /** 已回滚。 */
    ROLLBACK,
    /** 已归档。 */
    ARCHIVED
}
