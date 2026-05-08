package com.sinz.iot.service;

import com.sinz.iot.dto.DeviceBindRequest;
import com.sinz.iot.dto.OrderCreateRequest;
import com.sinz.iot.dto.SubscriptionCreateRequest;
import com.sinz.iot.dto.UserCreateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 非 AI 业务服务。
 *
 * <p>覆盖岗位要求中的用户、家长、设备绑定、订单、月费订阅等业务模块。</p>
 */
@Service
@RequiredArgsConstructor
public class BusinessService {

    private final JdbcTemplate jdbcTemplate;

    /** 创建用户账号。 */
    public void createUser(UserCreateRequest request) {
        jdbcTemplate.update("""
                INSERT INTO iot_user_account(username, nickname, phone, role)
                VALUES (?, ?, ?, ?)
                """, request.username(), request.nickname(), request.phone(), request.role() == null ? "PARENT" : request.role());
    }

    /** 查询用户列表。 */
    public List<Map<String, Object>> users() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_user_account ORDER BY id DESC");
    }

    /** 绑定设备到用户或家长账号。 */
    public void bindDevice(DeviceBindRequest request) {
        jdbcTemplate.update("""
                INSERT INTO iot_device_bind(sn, user_id, bind_role, status)
                VALUES (?, ?, ?, 'BOUND')
                ON DUPLICATE KEY UPDATE status = 'BOUND', bind_role = VALUES(bind_role), bound_at = NOW(), unbound_at = NULL
                """, request.sn(), request.userId(), request.bindRole() == null ? "OWNER" : request.bindRole());
        jdbcTemplate.update("UPDATE iot_device SET user_id = ? WHERE sn = ?", request.userId(), request.sn());
    }

    /** 查询设备绑定关系。 */
    public List<Map<String, Object>> binds() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_device_bind ORDER BY id DESC");
    }

    /** 创建订单。 */
    public Map<String, Object> createOrder(OrderCreateRequest request) {
        String orderNo = "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 6);
        jdbcTemplate.update("""
                INSERT INTO iot_order(order_no, user_id, order_type, amount_cent, related_sn)
                VALUES (?, ?, ?, ?, ?)
                """, orderNo, request.userId(), request.orderType(), request.amountCent(), request.relatedSn());
        return jdbcTemplate.queryForMap("SELECT * FROM iot_order WHERE order_no = ?", orderNo);
    }

    /** 将订单标记为已支付。 */
    public void payOrder(String orderNo) {
        jdbcTemplate.update("UPDATE iot_order SET status = 'PAID', paid_at = NOW() WHERE order_no = ?", orderNo);
    }

    /** 查询订单列表。 */
    public List<Map<String, Object>> orders() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_order ORDER BY id DESC");
    }

    /** 开通用户订阅。 */
    public void subscribe(SubscriptionCreateRequest request) {
        Map<String, Object> plan = jdbcTemplate.queryForMap(
                "SELECT * FROM iot_subscription_plan WHERE plan_code = ?", request.planCode());
        int months = ((Number) plan.get("period_months")).intValue();
        jdbcTemplate.update("""
                INSERT INTO iot_user_subscription(user_id, sn, plan_code, status, started_at, expired_at)
                VALUES (?, ?, ?, 'ACTIVE', ?, ?)
                """, request.userId(), request.sn(), request.planCode(), LocalDateTime.now(), LocalDateTime.now().plusMonths(months));
    }

    /** 查询订阅套餐。 */
    public List<Map<String, Object>> plans() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_subscription_plan ORDER BY id DESC");
    }

    /** 查询用户订阅。 */
    public List<Map<String, Object>> subscriptions() {
        return jdbcTemplate.queryForList("SELECT * FROM iot_user_subscription ORDER BY id DESC");
    }
}
