package com.sinz.iot.entity;

/**
 * 设备生命周期状态。
 */
public enum DeviceStatus {
    /** 新建但尚未白名单出货。 */
    NEW,
    /** 已完成工厂烧录并进入出货白名单。 */
    WHITELISTED,
    /** 已首次激活但当前不一定在线。 */
    ACTIVATED,
    /** MQTT 已连接或最近心跳正常。 */
    ONLINE,
    /** 心跳超时或主动断开。 */
    OFFLINE,
    /** 被安全策略拉黑。 */
    BLACKLISTED,
    /** 后台禁用。 */
    DISABLED
}
