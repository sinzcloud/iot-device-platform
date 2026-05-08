package com.sinz.iot.dto;

/** 开通订阅请求。 */
public record SubscriptionCreateRequest(Long userId, String sn, String planCode) {
}
