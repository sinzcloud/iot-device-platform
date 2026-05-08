package com.sinz.iot.repository;

import com.sinz.iot.entity.DeviceAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 设备审计日志数据访问层。
 */
public interface DeviceAuditLogRepository extends JpaRepository<DeviceAuditLog, Long> {

    /** 查询指定设备最近审计日志。 */
    List<DeviceAuditLog> findTop50BySnOrderByIdDesc(String sn);
}
