SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE IF NOT EXISTS iot_product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    product_name VARCHAR(128) NOT NULL COMMENT '产品名称',
    model VARCHAR(64) DEFAULT NULL COMMENT '默认设备型号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_product_key (product_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'IoT产品表';

CREATE TABLE IF NOT EXISTS iot_production_batch (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    batch_no VARCHAR(64) NOT NULL COMMENT '生产批次号',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    plan_count INT DEFAULT 0 COMMENT '计划生产数量',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_batch_no (batch_no),
    KEY idx_batch_product_key (product_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'PCBA生产批次表';

CREATE TABLE IF NOT EXISTS iot_device (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) NOT NULL COMMENT '设备唯一序列号',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    device_name VARCHAR(64) NOT NULL COMMENT '设备名称或MQTT用户名',
    device_secret VARCHAR(128) NOT NULL COMMENT '一机一密DeviceSecret演示值，生产建议加密存储',
    secret_hash VARCHAR(64) DEFAULT NULL COMMENT 'DeviceSecret哈希值',
    mac VARCHAR(64) DEFAULT NULL COMMENT '设备MAC地址',
    chip_id VARCHAR(64) DEFAULT NULL COMMENT '芯片唯一ID',
    batch_no VARCHAR(64) DEFAULT NULL COMMENT '生产批次号',
    model VARCHAR(64) DEFAULT NULL COMMENT '设备型号',
    region VARCHAR(64) DEFAULT NULL COMMENT '销售或部署地区',
    firmware_version VARCHAR(64) DEFAULT NULL COMMENT '当前固件版本',
    target_firmware_version VARCHAR(64) DEFAULT NULL COMMENT '目标升级固件版本',
    status VARCHAR(20) NOT NULL DEFAULT 'NEW' COMMENT '设备状态：NEW/WHITELISTED/ACTIVATED/ONLINE/OFFLINE/BLACKLISTED/DISABLED',
    whitelisted TINYINT(1) DEFAULT 0 COMMENT '是否进入出货白名单',
    activated TINYINT(1) DEFAULT 0 COMMENT '是否已首次激活',
    blacklisted TINYINT(1) DEFAULT 0 COMMENT '是否已拉黑吊销',
    user_id BIGINT DEFAULT NULL COMMENT '绑定用户或家长账号ID',
    activation_token VARCHAR(128) DEFAULT NULL COMMENT '首次激活后下发的临时Token',
    last_ip VARCHAR(128) DEFAULT NULL COMMENT '最近连接IP',
    manufactured_at DATETIME DEFAULT NULL COMMENT '生产烧录时间',
    shipped_at DATETIME DEFAULT NULL COMMENT '出货时间',
    first_activated_at DATETIME DEFAULT NULL COMMENT '首次激活时间',
    last_online_at DATETIME DEFAULT NULL COMMENT '最近上线时间',
    last_heartbeat_at DATETIME DEFAULT NULL COMMENT '最近心跳时间',
    disabled_at DATETIME DEFAULT NULL COMMENT '禁用或拉黑时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_iot_device_sn (sn),
    KEY idx_iot_device_product_key (product_key),
    KEY idx_iot_device_batch_no (batch_no),
    KEY idx_iot_device_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'IoT设备主表';

CREATE TABLE IF NOT EXISTS iot_device_shadow (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) NOT NULL COMMENT '设备唯一序列号',
    desired_json LONGTEXT COMMENT '云端期望状态JSON',
    reported_json LONGTEXT COMMENT '设备实际上报状态JSON',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_shadow_sn (sn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备影子表';

CREATE TABLE IF NOT EXISTS iot_device_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) DEFAULT NULL COMMENT '设备唯一序列号',
    action VARCHAR(64) DEFAULT NULL COMMENT '操作类型',
    result VARCHAR(32) DEFAULT NULL COMMENT '操作结果',
    detail VARCHAR(1024) DEFAULT NULL COMMENT '操作详情',
    operator VARCHAR(64) DEFAULT NULL COMMENT '操作人或系统来源',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_audit_sn (sn),
    KEY idx_audit_action (action)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备审计日志表';

CREATE TABLE IF NOT EXISTS iot_ota_package (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    version VARCHAR(64) NOT NULL COMMENT '固件版本号',
    model VARCHAR(64) DEFAULT NULL COMMENT '适配设备型号',
    url VARCHAR(512) NOT NULL COMMENT '固件下载地址',
    sha256 VARCHAR(128) NOT NULL COMMENT '固件SHA256完整性校验值',
    signature VARCHAR(512) NOT NULL COMMENT '固件签名值，设备端使用公钥验签',
    signature_alg VARCHAR(64) DEFAULT NULL COMMENT '签名算法，例如RSA-SHA256',
    min_version VARCHAR(64) DEFAULT NULL COMMENT '允许升级的最低版本',
    rollback_version VARCHAR(64) DEFAULT NULL COMMENT '失败回滚版本',
    size_bytes BIGINT DEFAULT NULL COMMENT '固件大小，单位字节',
    changelog LONGTEXT COMMENT '升级说明',
    force_upgrade TINYINT(1) DEFAULT 0 COMMENT '是否强制升级',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '固件状态：DRAFT/GRAY/PUBLISHED/PAUSED/ROLLBACK/ARCHIVED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    KEY idx_ota_package_product_key (product_key),
    KEY idx_ota_package_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OTA固件包表';

CREATE TABLE IF NOT EXISTS iot_ota_campaign (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    package_id BIGINT NOT NULL COMMENT '固件包ID',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    name VARCHAR(128) DEFAULT NULL COMMENT '灰度活动名称',
    strategy VARCHAR(32) DEFAULT 'HASH_PERCENT' COMMENT '灰度策略：HASH_PERCENT/ALL',
    percentage INT DEFAULT 10 COMMENT '灰度百分比',
    batch_nos VARCHAR(512) DEFAULT NULL COMMENT '命中批次号，多个用逗号分隔',
    regions VARCHAR(512) DEFAULT NULL COMMENT '命中地区，多个用逗号分隔',
    models VARCHAR(512) DEFAULT NULL COMMENT '命中型号，多个用逗号分隔',
    status VARCHAR(32) DEFAULT 'RUNNING' COMMENT '活动状态',
    start_at DATETIME DEFAULT NULL COMMENT '开始时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_campaign_package_id (package_id),
    KEY idx_campaign_product_key (product_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OTA灰度活动表';

CREATE TABLE IF NOT EXISTS iot_ota_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    campaign_id BIGINT DEFAULT NULL COMMENT '灰度活动ID',
    package_id BIGINT NOT NULL COMMENT '固件包ID',
    sn VARCHAR(64) NOT NULL COMMENT '设备唯一序列号',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '任务状态：PENDING/DOWNLOADING/VERIFYING/INSTALLING/SUCCESS/FAILED/ROLLBACK',
    progress INT DEFAULT 0 COMMENT '升级进度0-100',
    message VARCHAR(512) DEFAULT NULL COMMENT '设备上报消息或失败原因',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    started_at DATETIME DEFAULT NULL COMMENT '开始时间',
    finished_at DATETIME DEFAULT NULL COMMENT '完成时间',
    KEY idx_ota_task_sn (sn),
    KEY idx_ota_task_package_id (package_id),
    KEY idx_ota_task_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'OTA单设备升级任务表';



-- PCBA 出货白名单表：生产系统烧录后导入，设备首次激活前必须存在于该表
CREATE TABLE IF NOT EXISTS device_factory (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识，例如 learn-box',
    sn VARCHAR(64) NOT NULL COMMENT '设备唯一序列号，通常贴在设备外壳或包装盒',
    device_name VARCHAR(64) NOT NULL COMMENT '设备 MQTT 用户名或设备名称',
    device_secret VARCHAR(128) NOT NULL COMMENT '一机一密 DeviceSecret，生产环境建议加密存储或只存哈希',
    secret_hash VARCHAR(128) DEFAULT NULL COMMENT 'DeviceSecret 的 SHA256 哈希，用于避免明文比对',
    mac VARCHAR(64) DEFAULT NULL COMMENT '设备 MAC 地址，用于辅助防克隆',
    chip_id VARCHAR(64) DEFAULT NULL COMMENT '芯片唯一 ID，用于首次激活绑定硬件指纹',
    batch_no VARCHAR(64) DEFAULT NULL COMMENT '生产批次号',
    model VARCHAR(64) DEFAULT NULL COMMENT '设备型号',
    region VARCHAR(64) DEFAULT NULL COMMENT '出货或销售区域',
    firmware_version VARCHAR(64) DEFAULT '1.0.0' COMMENT '出厂固件版本',
    whitelist_status VARCHAR(32) DEFAULT 'WHITELISTED' COMMENT '白名单状态：WHITELISTED/ACTIVATED/DISABLED',
    activated TINYINT(1) DEFAULT 0 COMMENT '是否已首次激活',
    burned_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '生产烧录时间',
    shipped_at DATETIME DEFAULT NULL COMMENT '出货时间',
    activated_at DATETIME DEFAULT NULL COMMENT '首次激活时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_device_factory_sn (sn),
    UNIQUE KEY uk_device_factory_device_name (device_name),
    KEY idx_device_factory_product_key (product_key),
    KEY idx_device_factory_batch_no (batch_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'PCBA生产烧录与出货白名单表';

-- 设备黑名单表：用于拉黑、吊销、冻结被盗或异常设备
CREATE TABLE IF NOT EXISTS device_blacklist (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) NOT NULL COMMENT '被拉黑的设备SN',
    device_name VARCHAR(64) DEFAULT NULL COMMENT '设备名称或MQTT用户名',
    reason VARCHAR(512) NOT NULL COMMENT '拉黑原因，例如被盗、克隆、异常攻击',
    revoke_type VARCHAR(32) DEFAULT 'BLACKLIST' COMMENT '吊销类型：BLACKLIST/DISABLE/CERT_REVOKE',
    operator VARCHAR(64) DEFAULT 'admin' COMMENT '操作人',
    expired_at DATETIME DEFAULT NULL COMMENT '过期时间，空表示永久生效',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_device_blacklist_sn (sn),
    KEY idx_device_blacklist_device_name (device_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备黑名单与吊销表';

-- Bootstrap 动态地址配置表：设备只烧录引导地址，真实 MQTT/API/OTA 地址由该表动态下发
CREATE TABLE IF NOT EXISTS iot_bootstrap_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    product_key VARCHAR(64) NOT NULL COMMENT '产品唯一标识',
    env VARCHAR(32) DEFAULT 'prod' COMMENT '环境：dev/test/prod',
    mqtt_tcp_url VARCHAR(256) NOT NULL COMMENT 'MQTT TCP 接入地址，例如 tcp://emqx:1883',
    mqtt_ws_url VARCHAR(256) NOT NULL COMMENT 'MQTT WebSocket 接入地址，例如 ws://localhost:8083/mqtt',
    api_base_url VARCHAR(256) NOT NULL COMMENT '设备 HTTP API 地址',
    ota_base_url VARCHAR(256) NOT NULL COMMENT 'OTA 下载或检查服务地址',
    config_version INT DEFAULT 1 COMMENT '配置版本号，设备发现版本变化后更新本地缓存',
    backup_mqtt_tcp_url VARCHAR(256) DEFAULT NULL COMMENT '备用 MQTT TCP 地址',
    backup_api_base_url VARCHAR(256) DEFAULT NULL COMMENT '备用 API 地址',
    enabled TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    remark VARCHAR(512) DEFAULT NULL COMMENT '备注说明',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_bootstrap_product_env (product_key, env)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备Bootstrap动态接入配置表';

-- 设备命令表：云端下发命令，设备通过 MQTT 接收并上报执行结果
CREATE TABLE IF NOT EXISTS iot_device_command (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    command_id VARCHAR(64) NOT NULL COMMENT '命令业务ID，用于设备端幂等处理',
    sn VARCHAR(64) NOT NULL COMMENT '目标设备SN',
    command_type VARCHAR(64) NOT NULL COMMENT '命令类型，例如 reboot、sync_config、play_audio',
    payload LONGTEXT COMMENT '命令参数JSON',
    qos INT DEFAULT 1 COMMENT 'MQTT QoS等级',
    status VARCHAR(32) DEFAULT 'PENDING' COMMENT '状态：PENDING/SENT/ACKED/SUCCESS/FAILED/TIMEOUT',
    result_message VARCHAR(512) DEFAULT NULL COMMENT '设备执行结果或失败原因',
    expired_at DATETIME DEFAULT NULL COMMENT '命令过期时间',
    sent_at DATETIME DEFAULT NULL COMMENT '下发时间',
    acked_at DATETIME DEFAULT NULL COMMENT '设备确认收到时间',
    finished_at DATETIME DEFAULT NULL COMMENT '执行完成时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_device_command_id (command_id),
    KEY idx_device_command_sn (sn),
    KEY idx_device_command_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备命令下发表';

-- 用户账号表：演示家长、会员等业务用户
CREATE TABLE IF NOT EXISTS iot_user_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(64) NOT NULL COMMENT '登录用户名',
    nickname VARCHAR(64) DEFAULT NULL COMMENT '昵称',
    phone VARCHAR(32) DEFAULT NULL COMMENT '手机号',
    role VARCHAR(32) DEFAULT 'PARENT' COMMENT '角色：PARENT/CHILD/ADMIN',
    status VARCHAR(32) DEFAULT 'NORMAL' COMMENT '账号状态：NORMAL/DISABLED',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_account_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户账号表';

-- 家长孩子关系表：用于学习机、儿童硬件等场景
CREATE TABLE IF NOT EXISTS iot_parent_child (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    parent_user_id BIGINT NOT NULL COMMENT '家长用户ID',
    child_user_id BIGINT NOT NULL COMMENT '孩子用户ID',
    relation VARCHAR(32) DEFAULT 'GUARDIAN' COMMENT '关系：GUARDIAN/FATHER/MOTHER',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_parent_child (parent_user_id, child_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '家长与孩子绑定关系表';

-- 用户设备绑定表：同一设备可以被主账号绑定，也可扩展家庭成员授权
CREATE TABLE IF NOT EXISTS iot_device_bind (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) NOT NULL COMMENT '设备SN',
    user_id BIGINT NOT NULL COMMENT '绑定用户ID',
    bind_role VARCHAR(32) DEFAULT 'OWNER' COMMENT '绑定角色：OWNER/MEMBER',
    status VARCHAR(32) DEFAULT 'BOUND' COMMENT '绑定状态：BOUND/UNBOUND',
    bound_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    unbound_at DATETIME DEFAULT NULL COMMENT '解绑时间',
    UNIQUE KEY uk_device_owner (sn, user_id),
    KEY idx_device_bind_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户设备绑定表';

-- 订阅套餐表：月费、年费、增值服务等
CREATE TABLE IF NOT EXISTS iot_subscription_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    plan_code VARCHAR(64) NOT NULL COMMENT '套餐编码',
    plan_name VARCHAR(128) NOT NULL COMMENT '套餐名称',
    price_cent BIGINT NOT NULL COMMENT '价格，单位分',
    period_months INT DEFAULT 1 COMMENT '订阅周期，单位月',
    enabled TINYINT(1) DEFAULT 1 COMMENT '是否启用',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_plan_code (plan_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订阅套餐表';

-- 用户订阅表：记录某个用户或设备的会员权益
CREATE TABLE IF NOT EXISTS iot_user_subscription (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    sn VARCHAR(64) DEFAULT NULL COMMENT '关联设备SN，可为空表示账号级会员',
    plan_code VARCHAR(64) NOT NULL COMMENT '套餐编码',
    status VARCHAR(32) DEFAULT 'ACTIVE' COMMENT '订阅状态：ACTIVE/EXPIRED/CANCELED',
    started_at DATETIME NOT NULL COMMENT '开始时间',
    expired_at DATETIME NOT NULL COMMENT '到期时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_subscription_user_id (user_id),
    KEY idx_subscription_sn (sn)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户订阅权益表';

-- 订单表：用于购买设备、月费订阅、增值服务
CREATE TABLE IF NOT EXISTS iot_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    order_no VARCHAR(64) NOT NULL COMMENT '订单号',
    user_id BIGINT NOT NULL COMMENT '下单用户ID',
    order_type VARCHAR(32) DEFAULT 'SUBSCRIPTION' COMMENT '订单类型：DEVICE/SUBSCRIPTION/SERVICE',
    amount_cent BIGINT NOT NULL COMMENT '订单金额，单位分',
    status VARCHAR(32) DEFAULT 'CREATED' COMMENT '订单状态：CREATED/PAID/CLOSED/REFUNDED',
    related_sn VARCHAR(64) DEFAULT NULL COMMENT '关联设备SN',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    paid_at DATETIME DEFAULT NULL COMMENT '支付时间',
    UNIQUE KEY uk_iot_order_no (order_no),
    KEY idx_order_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '业务订单表';

INSERT IGNORE INTO iot_bootstrap_config(product_key, env, mqtt_tcp_url, mqtt_ws_url, api_base_url, ota_base_url, config_version, remark)
VALUES('learn-box', 'prod', 'tcp://localhost:1883', 'ws://localhost:8083/mqtt', 'http://localhost:8080/api', 'http://localhost:8080/api/ota', 1, '本地Docker演示环境');

INSERT IGNORE INTO iot_subscription_plan(plan_code, plan_name, price_cent, period_months)
VALUES('MONTHLY_VIP', '月费会员', 1990, 1), ('YEARLY_VIP', '年费会员', 19900, 12);

SET FOREIGN_KEY_CHECKS = 1;

-- 设备证书表：保存 PKI 签发的设备证书、吊销状态和硬件指纹绑定关系
CREATE TABLE IF NOT EXISTS iot_device_cert (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    sn VARCHAR(64) NOT NULL COMMENT '设备SN',
    chip_id VARCHAR(128) NOT NULL COMMENT '芯片唯一ID，用于证书与硬件绑定，防止克隆',
    secure_element_type VARCHAR(64) DEFAULT 'SOFTWARE_DEMO' COMMENT '安全芯片类型：SOFTWARE_DEMO/SE/TPM/ATECC608A',
    cert_serial VARCHAR(128) NOT NULL COMMENT 'X.509证书序列号',
    subject VARCHAR(512) DEFAULT NULL COMMENT '证书主题，例如 CN=SN-WEB-0001,OU=CHIP-001,O=Sinz IoT',
    cert_pem LONGTEXT NOT NULL COMMENT 'PEM格式设备证书',
    private_key_pem LONGTEXT DEFAULT NULL COMMENT 'PEM格式设备私钥；仅演示环境保存，生产禁止落库',
    ca_cert_pem LONGTEXT DEFAULT NULL COMMENT 'PEM格式CA证书',
    fingerprint_sha256 VARCHAR(128) DEFAULT NULL COMMENT '证书SHA256指纹',
    revoked TINYINT(1) DEFAULT 0 COMMENT '是否已吊销',
    revoke_reason VARCHAR(512) DEFAULT NULL COMMENT '吊销原因',
    issued_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '签发时间',
    expires_at DATETIME DEFAULT NULL COMMENT '过期时间',
    revoked_at DATETIME DEFAULT NULL COMMENT '吊销时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_device_cert_serial (cert_serial),
    KEY idx_device_cert_sn (sn),
    KEY idx_device_cert_revoked (revoked)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '设备PKI证书与吊销状态表';
