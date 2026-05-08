package com.sinz.iot.controller;

import com.sinz.iot.dto.*;
import com.sinz.iot.service.BusinessService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** 用户、家长、订单、订阅和设备绑定业务接口。 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/business")
public class BusinessController {

    private final BusinessService businessService;

    /** 创建业务用户。 */
    @PostMapping("/users")
    public ApiResult<?> createUser(@RequestBody UserCreateRequest request) {
        businessService.createUser(request);
        return ApiResult.ok(true);
    }

    /** 查询用户。 */
    @GetMapping("/users")
    public ApiResult<?> users() {
        return ApiResult.ok(businessService.users());
    }

    /** 绑定设备。 */
    @PostMapping("/device-binds")
    public ApiResult<?> bindDevice(@RequestBody DeviceBindRequest request) {
        businessService.bindDevice(request);
        return ApiResult.ok(true);
    }

    /** 查询绑定关系。 */
    @GetMapping("/device-binds")
    public ApiResult<?> binds() {
        return ApiResult.ok(businessService.binds());
    }

    /** 创建订单。 */
    @PostMapping("/orders")
    public ApiResult<?> createOrder(@RequestBody OrderCreateRequest request) {
        return ApiResult.ok(businessService.createOrder(request));
    }

    /** 支付订单。 */
    @PostMapping("/orders/{orderNo}/pay")
    public ApiResult<?> payOrder(@PathVariable String orderNo) {
        businessService.payOrder(orderNo);
        return ApiResult.ok(true);
    }

    /** 查询订单。 */
    @GetMapping("/orders")
    public ApiResult<?> orders() {
        return ApiResult.ok(businessService.orders());
    }

    /** 查询套餐。 */
    @GetMapping("/plans")
    public ApiResult<?> plans() {
        return ApiResult.ok(businessService.plans());
    }

    /** 开通订阅。 */
    @PostMapping("/subscriptions")
    public ApiResult<?> subscribe(@RequestBody SubscriptionCreateRequest request) {
        businessService.subscribe(request);
        return ApiResult.ok(true);
    }

    /** 查询订阅。 */
    @GetMapping("/subscriptions")
    public ApiResult<?> subscriptions() {
        return ApiResult.ok(businessService.subscriptions());
    }
}
