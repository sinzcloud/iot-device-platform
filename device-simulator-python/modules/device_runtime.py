# -*- coding: utf-8 -*-
"""设备运行时。"""
from __future__ import annotations

import json
import random
import threading
import time
from typing import Any, Dict

from .http_api import BackendApi
from .logger import DeviceLogger
from .mqtt_device import MqttDeviceClient
from .ota import OtaManager
from .ble_provision import BleProvisionServer


class DeviceRuntime:
    """模拟真实设备完整生命周期。"""

    def __init__(self, config: Dict[str, Any]):
        self.config = config
        self.device_id = config["deviceId"]
        self.logger = DeviceLogger(self.device_id)
        self.api = BackendApi(config, self.logger)
        self.mqtt = MqttDeviceClient(config, self.logger)
        self.ota = OtaManager(config, self.api, self.mqtt, self.logger)
        self._stop = threading.Event()

    def run(self) -> None:
        """执行配网、Bootstrap、激活、MQTT 连接并启动周期任务。"""
        self._wait_ble_provision_if_needed()
        bootstrap = self.api.bootstrap()
        self._merge_bootstrap(bootstrap)
        self.api.activate()
        self.api.online()
        self.mqtt.apply_bootstrap(bootstrap)
        self.mqtt.connect()
        self.mqtt.subscribe_command(self._handle_command)
        self._start_periodic_tasks()
        self.logger.info("设备模拟器已启动，按 Ctrl+C 退出")
        try:
            while not self._stop.is_set():
                self._simulate_network_if_needed()
                time.sleep(1)
        except KeyboardInterrupt:
            self.logger.warn("收到退出信号")
        finally:
            self.stop()

    def stop(self) -> None:
        """停止设备模拟器。"""
        self._stop.set()
        self.mqtt.disconnect()


    def _wait_ble_provision_if_needed(self) -> None:
        """模拟真实 BLE 配网：设备未联网前不访问云端，等待 App 写入 Wi-Fi 后再继续。"""
        provisioning = self.config.get("provisioning", {})
        runtime = self.config.get("runtime", {})
        wait_enabled = bool(provisioning.get("waitBeforeNetwork") or runtime.get("waitProvisionBeforeNetwork"))
        if not wait_enabled:
            return

        host = provisioning.get("bleHost", "127.0.0.1")
        port = int(provisioning.get("blePort", 19090))
        timeout_seconds = int(provisioning.get("timeoutSeconds", 0))
        ble = BleProvisionServer(self.device_id, host, port, self.logger)
        ble.start()
        payload = ble.wait_for_provision(timeout_seconds)
        self.config["wifi"] = {
            "ssid": payload.get("ssid"),
            "password": payload.get("password") or payload.get("wifiPassword"),
            "provisionMode": "BLE_SIMULATED",
        }
        self.logger.info("设备已收到 Wi-Fi 配置，模拟连接路由器成功，开始访问云端")
        ble.stop()

    def _merge_bootstrap(self, data: Dict[str, Any]) -> None:
        """将 Bootstrap 返回合并到本地配置。"""
        if not data:
            return
        if data.get("apiBase"):
            self.config["apiBase"] = data["apiBase"]
        if data.get("otaUrl"):
            self.config["otaUrl"] = data["otaUrl"]

    def _start_periodic_tasks(self) -> None:
        """启动心跳、影子、OTA 三个周期任务。"""
        threading.Thread(target=self._heartbeat_loop, daemon=True).start()
        threading.Thread(target=self._shadow_loop, daemon=True).start()
        threading.Thread(target=self._ota_loop, daemon=True).start()
        threading.Thread(target=self._command_poll_loop, daemon=True).start()

    def _heartbeat_loop(self) -> None:
        """周期上报心跳。"""
        seconds = int(self.config.get("runtime", {}).get("heartbeatSeconds", 10))
        while not self._stop.is_set():
            payload = {
                "deviceId": self.device_id,
                "status": "ONLINE",
                "firmwareVersion": self.config.get("firmwareVersion"),
                "chipId": self.config.get("chipId"),
                "ts": int(time.time()),
            }
            self.mqtt.publish_json(f"device/{self.device_id}/heartbeat", payload)
            self.api.heartbeat()
            self.logger.info("心跳已上报")
            time.sleep(seconds)

    def _shadow_loop(self) -> None:
        """周期上报设备影子 reported 状态。"""
        seconds = int(self.config.get("runtime", {}).get("shadowSeconds", 15))
        while not self._stop.is_set():
            payload = {
                "deviceId": self.device_id,
                "reported": {
                    "power": "on",
                    "volume": random.randint(10, 80),
                    "temperature": random.randint(25, 45),
                    "firmwareVersion": self.config.get("firmwareVersion"),
                    "network": "wifi",
                },
                "ts": int(time.time()),
            }
            self.mqtt.publish_json(f"device/{self.device_id}/shadow/report", payload)
            self.api.report_shadow(payload["reported"])
            self.logger.info("影子 reported 已上报")
            time.sleep(seconds)

    def _ota_loop(self) -> None:
        """周期检查 OTA。"""
        seconds = int(self.config.get("runtime", {}).get("otaCheckSeconds", 30))
        while not self._stop.is_set():
            self.ota.check_and_upgrade()
            time.sleep(seconds)


    def _command_poll_loop(self) -> None:
        """周期拉取后端 /api/commands/pending/{sn} 中的待执行命令。"""
        seconds = int(self.config.get("runtime", {}).get("commandPollSeconds", 5))
        while not self._stop.is_set():
            for command in self.api.pending_commands():
                command_id = command.get("command_id") or command.get("commandId")
                if command_id:
                    self.api.mark_command_sent(str(command_id))
                self._handle_command(command)
            time.sleep(seconds)

    def _handle_command(self, command: Dict[str, Any]) -> None:
        """处理云端命令并发送 ACK。"""
        cmd = command.get("cmd") or command.get("command") or command.get("type") or command.get("command_type") or command.get("commandType")
        command_id = command.get("commandId") or command.get("command_id") or command.get("id") or f"cmd-{int(time.time())}"
        self.logger.info(f"执行命令: {cmd}")
        if cmd in ("upgrade", "ota"):
            self.ota.upgrade(command)
            return
        if cmd == "reboot":
            self._ack(command_id, cmd, True, "设备已模拟重启")
            return
        if cmd in ("setShadow", "set_property"):
            self._ack(command_id, cmd, True, "属性已设置")
            return
        self._ack(command_id, cmd or "unknown", True, "命令已执行")

    def _ack(self, command_id: str, cmd: str, success: bool, message: str) -> None:
        """发送命令 ACK。"""
        status = "SUCCESS" if success else "FAILED"
        self.mqtt.publish_json(
            f"device/{self.device_id}/command/ack",
            {
                "deviceId": self.device_id,
                "commandId": command_id,
                "cmd": cmd,
                "success": success,
                "message": message,
                "ts": int(time.time()),
            },
        )
        self.api.command_report(command_id, status, message)

    def _simulate_network_if_needed(self) -> None:
        """按配置随机模拟掉线。"""
        percent = int(self.config.get("runtime", {}).get("simulateOfflinePercent", 0))
        if percent > 0 and random.randint(1, 100) <= percent:
            self.mqtt.simulate_offline_once(seconds=5)
