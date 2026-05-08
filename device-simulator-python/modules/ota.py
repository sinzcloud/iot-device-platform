# -*- coding: utf-8 -*-
"""OTA 升级模拟。"""
from __future__ import annotations

import random
import time
from pathlib import Path
from typing import Any, Dict, Optional

import requests

from .crypto_utils import sha256_hex, verify_rsa_signature


class OtaManager:
    """模拟设备固件下载、SHA256 校验、RSA 验签和状态上报。"""

    def __init__(self, config: Dict[str, Any], api, mqtt_client, logger):
        self.config = config
        self.api = api
        self.mqtt = mqtt_client
        self.logger = logger
        self.download_dir = Path("downloads")
        self.download_dir.mkdir(exist_ok=True)

    def check_and_upgrade(self) -> None:
        """检查并执行 OTA。"""
        upgrade = self.api.ota_check()
        if upgrade:
            self.upgrade(upgrade)

    def upgrade(self, upgrade: Dict[str, Any]) -> None:
        """执行 OTA 状态机。"""
        task_id = str(upgrade.get("taskId") or upgrade.get("id") or "")
        version = upgrade.get("version") or upgrade.get("targetVersion") or "unknown"
        url = upgrade.get("url") or upgrade.get("firmwareUrl") or upgrade.get("downloadUrl")
        expected_sha256 = upgrade.get("sha256") or upgrade.get("sha256Hex")
        signature = upgrade.get("signature")
        public_key = upgrade.get("publicKeyPem") or upgrade.get("publicKey")
        fail_percent = int(self.config.get("runtime", {}).get("simulateOtaFailPercent", 0))

        if not url:
            self.logger.warn("OTA 数据缺少下载地址，跳过")
            return

        self.logger.info(f"OTA 开始，目标版本={version}")
        self.api.ota_report(task_id, "DOWNLOADING", 10, "开始下载")
        self._publish_ota_status(task_id, "DOWNLOADING", 10)

        try:
            content = requests.get(url, timeout=20).content
            firmware_path = self.download_dir / f"firmware-{version}.bin"
            firmware_path.write_bytes(content)

            self.api.ota_report(task_id, "VERIFYING", 60, "开始校验")
            self._publish_ota_status(task_id, "VERIFYING", 60)

            actual_sha256 = sha256_hex(content)
            if expected_sha256 and actual_sha256.lower() != str(expected_sha256).lower():
                self._fail(task_id, "VERIFY_FAILED", f"SHA256 不匹配 actual={actual_sha256}")
                return

            if public_key and signature and not verify_rsa_signature(public_key, content, signature):
                self._fail(task_id, "SIGNATURE_FAILED", "RSA 签名验证失败")
                return

            if random.randint(1, 100) <= fail_percent:
                self._fail(task_id, "INSTALL_FAILED", "模拟 OTA 安装失败")
                return

            self.api.ota_report(task_id, "INSTALLING", 80, "安装中")
            self._publish_ota_status(task_id, "INSTALLING", 80)
            time.sleep(2)
            self.config["firmwareVersion"] = version
            self.api.ota_report(task_id, "SUCCESS", 100, "升级成功")
            self._publish_ota_status(task_id, "SUCCESS", 100)
            self.logger.info(f"OTA 成功，当前版本={version}")
        except Exception as exc:
            self._fail(task_id, "FAILED", str(exc))

    def _fail(self, task_id: str, status: str, message: str) -> None:
        """上报 OTA 失败。"""
        self.logger.error(f"OTA 失败: {status} {message}")
        self.api.ota_report(task_id, status, 0, message)
        self._publish_ota_status(task_id, status, 0, message)

    def _publish_ota_status(self, task_id: str, status: str, progress: int, message: str = "") -> None:
        """通过 MQTT 上报 OTA 状态。"""
        self.mqtt.publish_json(
            f"device/{self.config['deviceId']}/ota/report",
            {
                "deviceId": self.config["deviceId"],
                "taskId": task_id,
                "status": status,
                "progress": progress,
                "message": message,
                "version": self.config.get("firmwareVersion"),
                "ts": int(time.time()),
            },
        )
