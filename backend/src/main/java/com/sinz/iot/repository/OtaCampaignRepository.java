package com.sinz.iot.repository;

import com.sinz.iot.entity.OtaCampaign;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * OTA 灰度活动数据访问层。
 */
public interface OtaCampaignRepository extends JpaRepository<OtaCampaign, Long> {
}
