package com.sinz.iot.repository;

import com.sinz.iot.entity.OtaPackage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * OTA 固件包数据访问层。
 */
public interface OtaPackageRepository extends JpaRepository<OtaPackage, Long> {

    /** 根据产品查询固件包，最新创建的排前面。 */
    List<OtaPackage> findByProductKeyOrderByIdDesc(String productKey);
}
