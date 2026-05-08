package com.sinz.iot.repository;

import com.sinz.iot.entity.DeviceCertificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** 设备证书数据访问层。 */
public interface DeviceCertificateRepository extends JpaRepository<DeviceCertificate, Long> {

    /** 根据设备SN查询最新证书。 */
    Optional<DeviceCertificate> findTopBySnOrderByIdDesc(String sn);

    /** 根据证书序列号查询证书。 */
    Optional<DeviceCertificate> findByCertSerial(String certSerial);

    /** 查询某台设备全部证书。 */
    List<DeviceCertificate> findBySnOrderByIdDesc(String sn);
}
