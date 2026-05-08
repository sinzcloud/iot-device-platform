# -*- coding: utf-8 -*-
"""后端 HTTP API 客户端。

本文件的路径已经按当前 Spring Boot 后端真实 Controller 对齐：
- Bootstrap: GET  /api/bootstrap/configs?deviceId=xxx
- 激活:      POST /api/devices/activate
- 上线:      POST /api/devices/online
- 心跳:      POST /api/devices/heartbeat
- 影子:      POST /api/devices/{sn}/shadow
- OTA检查:   GET  /api/ota/check/{sn}
- OTA上报:   POST /api/ota/report
- 命令拉取:  GET  /api/commands/pending/{sn}
- 命令已发送:POST /api/commands/{commandId}/sent
- 命令上报:  POST /api/commands/report
"""
from __future__ import annotations

import json
from typing import Any, Dict, List, Optional

import requests

from .crypto_utils import sha256_hex


class BackendApi:
    """封装设备侧需要调用的后端接口。"""

    def __init__(self, config: Dict[str, Any], logger):
        self.config = config
        self.logger = logger
        self.api_base = config.get("apiBase", "http://localhost:8080").rstrip("/")
        self.paths = config.get("apiPaths", {})
        self.session = requests.Session()

    def _path(self, name: str, default: str, **kwargs: str) -> str:
        """读取配置中的接口路径，并替换 {sn}/{commandId} 占位符。"""
        path = self.paths.get(name, default)
        for key, value in kwargs.items():
            path = path.replace("{" + key + "}", str(value))
        return path

    def bootstrap(self) -> Dict[str, Any]:
        """拉取 Bootstrap 配置，包括 MQTT/API/OTA 地址。"""
        device_id = self.config["deviceId"]
        path = self._path("bootstrap", "/api/bootstrap/configs")
        url = f"{self.api_base}{path}"
        self.logger.info(f"Bootstrap 拉配置: {url}?deviceId={device_id}")
        resp = self.session.get(url, params={"deviceId": device_id}, timeout=8)
        self.logger.info(f"Bootstrap 响应: HTTP {resp.status_code} {resp.text}")
        data = self._parse_response(resp)
        return data if isinstance(data, dict) else {}

    def activate(self) -> Dict[str, Any]:
        """首次激活设备，包含 chipId 防克隆校验。

        后端 ActivateRequest 字段为：sn/productKey/deviceName/signature/firmwareVersion/mac/chipId/ip。
        后端签名公式为：SHA256(sn + ':' + deviceSecret + ':' + chipId).substring(0, 16)。
        """
        path = self._path("activate", "/api/devices/activate")
        url = f"{self.api_base}{path}"
        sn = self.config["deviceId"]
        chip_id = self.config.get("chipId", "")
        signature = sha256_hex(f"{sn}:{self.config['deviceSecret']}:{chip_id}")[:16]
        payload = {
            "sn": sn,
            "productKey": self.config.get("productKey", ""),
            "deviceName": self.config.get("deviceName", sn),
            "signature": signature,
            "firmwareVersion": self.config.get("firmwareVersion", "1.0.0"),
            "mac": self.config.get("mac", ""),
            "chipId": chip_id,
            "ip": self.config.get("ip", "127.0.0.1"),
        }
        self.logger.info(f"首次激活请求: {url}")
        resp = self.session.post(url, json=payload, timeout=8)
        self.logger.info(f"首次激活响应: HTTP {resp.status_code} {resp.text}")
        return self._parse_response(resp)

    def online(self) -> None:
        """调用后端上线接口，让数据库中的设备状态变为 ONLINE。"""
        path = self._path("online", "/api/devices/online")
        url = f"{self.api_base}{path}"
        payload = self._heartbeat_payload()
        try:
            resp = self.session.post(url, json=payload, timeout=8)
            self.logger.info(f"上线接口响应: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"上线接口调用失败: {exc}")

    def heartbeat(self) -> None:
        """调用后端心跳接口，刷新在线状态和最后心跳时间。"""
        path = self._path("heartbeat", "/api/devices/heartbeat")
        url = f"{self.api_base}{path}"
        try:
            resp = self.session.post(url, json=self._heartbeat_payload(), timeout=8)
            self.logger.info(f"HTTP 心跳响应: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"HTTP 心跳失败: {exc}")

    def report_shadow(self, reported: Dict[str, Any]) -> None:
        """调用后端设备影子接口，持久化 reported 状态。"""
        sn = self.config["deviceId"]
        path = self._path("shadow", "/api/devices/{sn}/shadow", sn=sn)
        url = f"{self.api_base}{path}"
        payload = {
            "reportedJson": json.dumps(reported, ensure_ascii=False),
            "desiredJson": None,
        }
        try:
            resp = self.session.post(url, json=payload, timeout=8)
            self.logger.info(f"HTTP 影子上报响应: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"HTTP 影子上报失败: {exc}")

    def ota_check(self) -> Optional[Dict[str, Any]]:
        """检查设备是否存在可升级固件。后端真实接口为 GET /api/ota/check/{sn}。"""
        sn = self.config["deviceId"]
        path = self._path("otaCheck", "/api/ota/check/{sn}", sn=sn)
        url = f"{self.api_base}{path}"
        try:
            resp = self.session.get(url, timeout=8)
            self.logger.info(f"OTA 检查响应: HTTP {resp.status_code} {resp.text}")
            data = self._parse_response(resp)
            if not data:
                self.logger.info("OTA 无新版本")
                return None
            self.logger.info(f"OTA 检查结果: {data}")
            return data
        except Exception as exc:
            self.logger.warn(f"OTA 检查失败，跳过: {exc}")
            return None

    def ota_report(self, task_id: str | int | None, status: str, progress: int = 0, message: str = "") -> None:
        """上报 OTA 状态。后端 OtaReportRequest 字段为 sn/taskId/status/progress/message。"""
        path = self._path("otaReport", "/api/ota/report")
        url = f"{self.api_base}{path}"
        payload = {
            "sn": self.config["deviceId"],
            "taskId": self._to_long_or_none(task_id),
            "status": status,
            "progress": progress,
            "message": message,
        }
        try:
            resp = self.session.post(url, json=payload, timeout=8)
            self.logger.info(f"OTA 上报 {status}: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"OTA 上报失败: {exc}")

    def pending_commands(self) -> List[Dict[str, Any]]:
        """拉取后端命令表中的待执行命令。"""
        sn = self.config["deviceId"]
        path = self._path("commandsPending", "/api/commands/pending/{sn}", sn=sn)
        url = f"{self.api_base}{path}"
        try:
            resp = self.session.get(url, timeout=8)
            data = self._parse_response(resp)
            return data if isinstance(data, list) else []
        except Exception as exc:
            self.logger.warn(f"拉取待执行命令失败: {exc}")
            return []

    def mark_command_sent(self, command_id: str) -> None:
        """通知后端命令已被设备拉取/发送。"""
        path = self._path("commandSent", "/api/commands/{commandId}/sent", commandId=command_id)
        url = f"{self.api_base}{path}"
        try:
            resp = self.session.post(url, timeout=8)
            self.logger.info(f"命令 {command_id} 标记 SENT: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"命令 {command_id} 标记 SENT 失败: {exc}")

    def command_report(self, command_id: str, status: str, result_message: str) -> None:
        """上报命令执行结果。后端 CommandReportRequest 字段为 commandId/status/resultMessage。"""
        path = self._path("commandReport", "/api/commands/report")
        url = f"{self.api_base}{path}"
        payload = {
            "commandId": command_id,
            "status": status,
            "resultMessage": result_message,
        }
        try:
            resp = self.session.post(url, json=payload, timeout=8)
            self.logger.info(f"命令 {command_id} 上报 {status}: HTTP {resp.status_code}")
            self._parse_response(resp)
        except Exception as exc:
            self.logger.warn(f"命令 {command_id} 上报失败: {exc}")

    def _heartbeat_payload(self) -> Dict[str, Any]:
        """构造后端 HeartbeatRequest。"""
        return {
            "sn": self.config["deviceId"],
            "firmwareVersion": self.config.get("firmwareVersion", "1.0.0"),
            "ip": self.config.get("ip", "127.0.0.1"),
        }

    def _parse_response(self, resp: requests.Response) -> Any:
        """兼容 ApiResult 和普通 JSON 两种返回。"""
        resp.raise_for_status()
        data = resp.json()
        if isinstance(data, dict) and "code" in data:
            if data.get("code") not in (0, 200):
                raise RuntimeError(data.get("message", "后端返回失败"))
            return data.get("data")
        return data

    @staticmethod
    def _to_long_or_none(value: str | int | None) -> Optional[int]:
        """把任务 ID 转成后端 Long。"""
        if value in (None, ""):
            return None
        try:
            return int(value)
        except Exception:
            return None
