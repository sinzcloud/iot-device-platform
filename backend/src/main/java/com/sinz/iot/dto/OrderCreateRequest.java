package com.sinz.iot.dto;

/** 创建订单请求。 */
public record OrderCreateRequest(Long userId, String orderType, Long amountCent, String relatedSn) {
}
