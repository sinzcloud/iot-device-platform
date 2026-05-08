package com.sinz.iot.repository;

import com.sinz.iot.entity.ProductionBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 生产批次数据访问层。
 */
public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {

    /** 根据批次号查询生产批次。 */
    Optional<ProductionBatch> findByBatchNo(String batchNo);
}
