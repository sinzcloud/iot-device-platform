package com.sinz.iot.entity;

/**
 * OTA 任务状态机。
 */
public enum TaskStatus {
    /** 等待设备拉取升级任务。 */
    PENDING,
    /** 固件下载中。 */
    DOWNLOADING,
    /** 固件签名或哈希校验中。 */
    VERIFYING,
    /** 固件安装中。 */
    INSTALLING,
    /** 升级成功。 */
    SUCCESS,
    /** 升级失败。 */
    FAILED,
    /** 已触发回滚。 */
    ROLLBACK
}
