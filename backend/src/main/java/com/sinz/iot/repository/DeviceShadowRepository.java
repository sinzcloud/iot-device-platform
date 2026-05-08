package com.sinz.iot.repository;

import com.sinz.iot.entity.DeviceShadow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 设备影子数据访问层。
 */
public interface DeviceShadowRepository extends JpaRepository<DeviceShadow, Long> {

    /** 根据设备 SN 查询影子。 */
    Optional<DeviceShadow> findBySn(String sn);
}
