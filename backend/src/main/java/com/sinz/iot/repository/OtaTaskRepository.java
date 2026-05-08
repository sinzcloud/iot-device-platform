package com.sinz.iot.repository;

import com.sinz.iot.entity.OtaTask;
import com.sinz.iot.entity.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * OTA 单设备任务数据访问层。
 */
public interface OtaTaskRepository extends JpaRepository<OtaTask, Long> {

    /** 查询设备最新 OTA 任务列表。 */
    List<OtaTask> findBySnOrderByIdDesc(String sn);

    /** 查询设备最新的指定状态任务。 */
    Optional<OtaTask> findFirstBySnAndStatusInOrderByIdDesc(String sn, List<TaskStatus> statuses);
}
