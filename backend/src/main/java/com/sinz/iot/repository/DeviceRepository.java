package com.sinz.iot.repository;

import com.sinz.iot.entity.Device;
import com.sinz.iot.entity.DeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 设备数据访问层。
 */
public interface DeviceRepository extends JpaRepository<Device, Long> {

    /** 根据 SN 查询设备。 */
    Optional<Device> findBySn(String sn);

    /** 根据产品查询设备列表。 */
    List<Device> findByProductKey(String productKey);

    /** 统计指定状态设备数量。 */
    long countByStatus(DeviceStatus status);
}
