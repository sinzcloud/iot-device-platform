package com.sinz.iot.repository;

import com.sinz.iot.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 产品数据访问层。
 */
public interface ProductRepository extends JpaRepository<Product, Long> {

    /** 根据 ProductKey 查询产品。 */
    Optional<Product> findByProductKey(String productKey);
}
