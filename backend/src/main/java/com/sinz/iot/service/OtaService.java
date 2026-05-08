package com.sinz.iot.service;

import com.sinz.iot.dto.*;
import com.sinz.iot.entity.*;
import com.sinz.iot.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * OTA 升级业务服务。
 *
 * <p>负责固件包管理、指定设备灰度、按规则创建灰度活动、设备检查升级、设备上报状态、失败回滚和统计。</p>
 */
@Service
@RequiredArgsConstructor
public class OtaService {

    private final OtaPackageRepository pkgRepo;
    private final OtaTaskRepository taskRepo;
    private final DeviceRepository deviceRepo;
    private final OtaCampaignRepository campaignRepo;
    private final CryptoService cryptoService;

    /**
     * 创建 OTA 固件包。
     *
     * @param request 固件包请求
     * @return 固件包实体
     */
    public OtaPackage create(OtaPackageRequest request) {
        return pkgRepo.save(OtaPackage.builder()
                .productKey(request.productKey())
                .version(request.version())
                .model(request.model())
                .url(request.url())
                .sha256(request.sha256())
                .signature(request.signature())
                .signatureAlg(request.signatureAlg())
                .minVersion(request.minVersion())
                .rollbackVersion(request.rollbackVersion())
                .sizeBytes(request.sizeBytes())
                .changelog(request.changelog())
                .forceUpgrade(Boolean.TRUE.equals(request.forceUpgrade()))
                .status(OtaStatus.DRAFT)
                .build());
    }

    /**
     * 指定设备灰度。
     *
     * @param request 灰度请求
     * @return 创建的 OTA 任务
     */
    @Transactional
    public List<OtaTask> gray(OtaGrayRequest request) {
        OtaPackage pkg = pkgRepo.findById(request.packageId()).orElseThrow();
        pkg.setStatus(OtaStatus.GRAY);
        pkgRepo.save(pkg);

        List<OtaTask> tasks = new ArrayList<>();
        for (String sn : request.sns()) {
            Device device = deviceRepo.findBySn(sn).orElseThrow();
            if (Boolean.TRUE.equals(device.getBlacklisted())) {
                continue;
            }
            tasks.add(taskRepo.save(OtaTask.builder()
                    .packageId(pkg.getId())
                    .sn(sn)
                    .status(TaskStatus.PENDING)
                    .progress(0)
                    .message("指定设备灰度待升级")
                    .build()));
        }
        return tasks;
    }

    /**
     * 创建 OTA 灰度活动并按策略生成任务。
     *
     * @param request 灰度活动请求
     * @return 活动和命中任务数量
     */
    @Transactional
    public Map<String, Object> createCampaign(OtaCampaignRequest request) {
        OtaPackage pkg = pkgRepo.findById(request.packageId()).orElseThrow();
        pkg.setStatus(OtaStatus.GRAY);
        pkgRepo.save(pkg);

        OtaCampaign campaign = campaignRepo.save(OtaCampaign.builder()
                .packageId(pkg.getId())
                .productKey(request.productKey())
                .name(request.name())
                .strategy(request.strategy() == null ? "HASH_PERCENT" : request.strategy())
                .percentage(request.percentage() == null ? 10 : request.percentage())
                .batchNos(request.batchNos())
                .regions(request.regions())
                .models(request.models())
                .status("RUNNING")
                .startAt(LocalDateTime.now())
                .build());

        List<OtaTask> created = new ArrayList<>();
        for (Device device : deviceRepo.findByProductKey(request.productKey())) {
            boolean duplicated = taskRepo.findBySnOrderByIdDesc(device.getSn()).stream()
                    .anyMatch(task -> Objects.equals(task.getPackageId(), pkg.getId()));
            if (!duplicated && match(device, campaign)) {
                created.add(taskRepo.save(OtaTask.builder()
                        .campaignId(campaign.getId())
                        .packageId(pkg.getId())
                        .sn(device.getSn())
                        .status(TaskStatus.PENDING)
                        .progress(0)
                        .message("命中灰度活动：" + campaign.getStrategy())
                        .build()));
            }
        }

        return Map.of("campaign", campaign, "taskCount", created.size(), "tasks", created);
    }

    /** 发布固件包。 */
    @Transactional
    public OtaPackage publish(Long id) {
        OtaPackage pkg = pkgRepo.findById(id).orElseThrow();
        pkg.setStatus(OtaStatus.PUBLISHED);
        return pkgRepo.save(pkg);
    }

    /**
     * 回滚固件包。
     *
     * <p>未成功的任务会被统一标记为 ROLLBACK，设备端下次检查时不会再获取该包。</p>
     */
    @Transactional
    public OtaPackage rollback(Long id) {
        OtaPackage pkg = pkgRepo.findById(id).orElseThrow();
        pkg.setStatus(OtaStatus.ROLLBACK);

        taskRepo.findAll().stream()
                .filter(task -> Objects.equals(task.getPackageId(), id))
                .filter(task -> task.getStatus() != TaskStatus.SUCCESS)
                .forEach(task -> {
                    task.setStatus(TaskStatus.ROLLBACK);
                    task.setMessage("固件包已回滚");
                    taskRepo.save(task);
                });
        return pkgRepo.save(pkg);
    }

    /**
     * 设备检查是否有可升级任务。
     *
     * @param sn 设备 SN
     * @return 升级任务和固件信息
     */
    public Optional<Map<String, Object>> check(String sn) {
        Optional<OtaTask> optionalTask = taskRepo.findFirstBySnAndStatusInOrderByIdDesc(
                sn,
                List.of(TaskStatus.PENDING, TaskStatus.FAILED)
        );
        if (optionalTask.isEmpty()) {
            return Optional.empty();
        }

        OtaTask task = optionalTask.get();
        OtaPackage pkg = pkgRepo.findById(task.getPackageId()).orElseThrow();
        if (pkg.getStatus() == OtaStatus.PAUSED
                || pkg.getStatus() == OtaStatus.ROLLBACK
                || pkg.getStatus() == OtaStatus.ARCHIVED) {
            return Optional.empty();
        }

        return Optional.of(Map.of(
                "taskId", task.getId(),
                "version", pkg.getVersion(),
                "url", pkg.getUrl(),
                "sha256", pkg.getSha256(),
                "signature", pkg.getSignature(),
                "signatureAlg", pkg.getSignatureAlg() == null ? "RSA-SHA256" : pkg.getSignatureAlg(),
                "sizeBytes", pkg.getSizeBytes() == null ? 0 : pkg.getSizeBytes(),
                "forceUpgrade", Boolean.TRUE.equals(pkg.getForceUpgrade()),
                "rollbackVersion", pkg.getRollbackVersion() == null ? "" : pkg.getRollbackVersion()
        ));
    }

    /**
     * 设备上报 OTA 状态机进度。
     *
     * @param request 设备上报请求
     * @return 更新后的任务
     */
    @Transactional
    public OtaTask report(OtaReportRequest request) {
        OtaTask task = taskRepo.findById(request.taskId()).orElseThrow();
        TaskStatus status = TaskStatus.valueOf(request.status());
        task.setProgress(request.progress() == null ? 0 : request.progress());
        task.setMessage(request.message());
        task.setStatus(status);
        if (task.getStartedAt() == null) {
            task.setStartedAt(LocalDateTime.now());
        }
        if (status == TaskStatus.SUCCESS || status == TaskStatus.FAILED || status == TaskStatus.ROLLBACK) {
            task.setFinishedAt(LocalDateTime.now());
        }

        OtaTask saved = taskRepo.save(task);
        if (status == TaskStatus.SUCCESS) {
            OtaPackage pkg = pkgRepo.findById(task.getPackageId()).orElseThrow();
            deviceRepo.findBySn(task.getSn()).ifPresent(device -> {
                device.setFirmwareVersion(pkg.getVersion());
                device.setTargetFirmwareVersion(null);
                deviceRepo.save(device);
            });
        }
        return saved;
    }

    /** 查询全部固件包。 */
    public List<OtaPackage> listPackages() {
        return pkgRepo.findAll();
    }

    /** 查询全部 OTA 任务。 */
    public List<OtaTask> listTasks() {
        return taskRepo.findAll();
    }

    /** 查询全部灰度活动。 */
    public List<OtaCampaign> listCampaigns() {
        return campaignRepo.findAll();
    }

    /**
     * 根据固件内容计算 SHA256 并生成演示签名。
     *
     * <p>真实系统通常由后端读取固件文件，计算 sha256 后使用 RSA/ECC 私钥签名。
     * 当前演示为了不依赖文件服务，使用传入文本模拟固件内容，并返回 SHA256 与 HMAC 签名。</p>
     */
    public Map<String, Object> signFirmware(String firmwareText) {
        String sha256 = cryptoService.sha256Hex(firmwareText == null ? "" : firmwareText);
        String signature = cryptoService.hmacSha256("demo-ota-private-key", sha256);
        return Map.of("sha256", sha256, "signature", signature, "signatureAlg", "HMAC-SHA256-DEMO");
    }

    /** 校验模拟固件内容与签名。 */
    public Map<String, Object> verifyFirmware(String firmwareText, String sha256, String signature) {
        String actualSha256 = cryptoService.sha256Hex(firmwareText == null ? "" : firmwareText);
        boolean shaOk = actualSha256.equalsIgnoreCase(sha256);
        boolean signOk = cryptoService.hmacSha256("demo-ota-private-key", sha256).equals(signature);
        return Map.of("sha256Ok", shaOk, "signatureOk", signOk, "actualSha256", actualSha256);
    }

    /** 查询 OTA 统计。 */
    public Map<String, Object> stats() {
        List<OtaTask> tasks = taskRepo.findAll();
        Map<String, Long> byStatus = Arrays.stream(TaskStatus.values())
                .collect(Collectors.toMap(Enum::name, status -> tasks.stream()
                        .filter(task -> task.getStatus() == status)
                        .count(), (a, b) -> a, LinkedHashMap::new));
        long success = byStatus.getOrDefault(TaskStatus.SUCCESS.name(), 0L);
        long failed = byStatus.getOrDefault(TaskStatus.FAILED.name(), 0L);
        long total = tasks.size();
        double successRate = total == 0 ? 0 : success * 100.0 / total;
        double failedRate = total == 0 ? 0 : failed * 100.0 / total;
        return Map.of("total", total, "successRate", successRate, "failedRate", failedRate, "byStatus", byStatus);
    }

    /** 判断逗号分隔字段是否包含指定值。 */
    private boolean contains(String csv, String value) {
        if (csv == null || csv.isBlank()) {
            return true;
        }
        if (value == null) {
            return false;
        }
        return Arrays.stream(csv.split(",")).map(String::trim).anyMatch(item -> item.equals(value));
    }

    /** 判断设备是否命中灰度活动。 */
    private boolean match(Device device, OtaCampaign campaign) {
        if (Boolean.TRUE.equals(device.getBlacklisted())) {
            return false;
        }
        if (!contains(campaign.getBatchNos(), device.getBatchNo())) {
            return false;
        }
        if (!contains(campaign.getRegions(), device.getRegion())) {
            return false;
        }
        if (!contains(campaign.getModels(), device.getModel())) {
            return false;
        }
        if ("ALL".equals(campaign.getStrategy())) {
            return true;
        }

        int percentage = campaign.getPercentage() == null ? 10 : campaign.getPercentage();
        int bucket = Math.abs(Objects.hash(device.getSn(), campaign.getId())) % 100;
        return bucket < percentage;
    }
}
