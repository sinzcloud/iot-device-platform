# -*- coding: utf-8 -*-
"""MQTT 设备客户端，支持 username/password 和 mTLS。"""
from __future__ import annotations

import json
import random
import ssl
import time
from pathlib import Path
from typing import Any, Callable, Dict, Optional

import paho.mqtt.client as mqtt

from .crypto_utils import sha256_hex


class MqttDeviceClient:
    """模拟真实设备的 MQTT 连接、订阅、发布和重连。"""

    def __init__(self, config: Dict[str, Any], logger):
        self.config = config
        self.logger = logger
        self.device_id = config["deviceId"]
        self.mqtt_cfg = config.get("mqtt", {})
        self.tls_cfg = config.get("tls", {})
        self.client: Optional[mqtt.Client] = None
        self.command_handler: Optional[Callable[[Dict[str, Any]], None]] = None
        self.connected = False

    def apply_bootstrap(self, bootstrap: Dict[str, Any]) -> None:
        """使用 Bootstrap 返回覆盖 MQTT 地址。"""
        if not bootstrap:
            return
        # 兼容不同后端字段命名。
        host = bootstrap.get("mqttHost") or bootstrap.get("mqtt_host") or bootstrap.get("host")
        port = bootstrap.get("mqttPort") or bootstrap.get("mqtt_port") or bootstrap.get("port")
        use_tls = bootstrap.get("useTls") if "useTls" in bootstrap else bootstrap.get("use_tls")
        if host:
            self.mqtt_cfg["host"] = host
        if port:
            self.mqtt_cfg["port"] = int(port)
        if use_tls is not None:
            self.mqtt_cfg["useTls"] = bool(use_tls)

    def connect(self) -> None:
        """连接 MQTT Broker。"""
        client_id = self.config.get("deviceName") or self.device_id
        clean_session = bool(self.mqtt_cfg.get("cleanSession", False))
        self.client = mqtt.Client(mqtt.CallbackAPIVersion.VERSION1, client_id=client_id, clean_session=clean_session)
        self.client.on_connect = self._on_connect
        self.client.on_disconnect = self._on_disconnect
        self.client.on_message = self._on_message

        if self.mqtt_cfg.get("useTls", False):
            self._configure_tls()
        else:
            self._configure_username_password()

        host = self.mqtt_cfg.get("host", "localhost")
        port = int(self.mqtt_cfg.get("port", 1883))
        keepalive = int(self.mqtt_cfg.get("keepalive", 60))
        self.logger.info(f"连接 MQTT {host}:{port}，TLS={self.mqtt_cfg.get('useTls', False)}")
        self.client.connect(host, port, keepalive)
        self.client.loop_start()

    def publish_json(self, topic: str, payload: Dict[str, Any], qos: Optional[int] = None) -> None:
        """发布 JSON 消息。"""
        if not self.client:
            return
        qos = int(self.mqtt_cfg.get("qos", 1) if qos is None else qos)
        body = json.dumps(payload, ensure_ascii=False)
        self.client.publish(topic, body, qos=qos)

    def subscribe_command(self, handler: Callable[[Dict[str, Any]], None]) -> None:
        """注册云端命令处理器。"""
        self.command_handler = handler
        if self.connected and self.client:
            self.client.subscribe(f"device/{self.device_id}/command", qos=int(self.mqtt_cfg.get("qos", 1)))

    def disconnect(self) -> None:
        """主动断开 MQTT。"""
        if self.client:
            self.client.disconnect()
            self.client.loop_stop()

    def simulate_offline_once(self, seconds: int = 5) -> None:
        """模拟设备短暂掉线并重连。"""
        if not self.client:
            return
        self.logger.warn(f"模拟掉线 {seconds} 秒")
        self.client.disconnect()
        time.sleep(seconds)
        try:
            self.client.reconnect()
        except Exception as exc:
            self.logger.error(f"重连失败: {exc}")

    def _configure_username_password(self) -> None:
        """配置用户名密码认证。"""
        username_mode = self.mqtt_cfg.get("usernameMode", "deviceId")
        username = self.config.get("deviceName") if username_mode == "deviceName" else self.device_id
        password_mode = self.mqtt_cfg.get("passwordMode", "sha256Secret")
        if password_mode == "rawSecret":
            password = self.config["deviceSecret"]
        else:
            password = sha256_hex(self.config["deviceSecret"])
        self.logger.info("MQTT 使用 username/password 连接")
        self.client.username_pw_set(username=username, password=password)

    def _configure_tls(self) -> None:
        """配置 mTLS 证书连接。"""
        ca = self.tls_cfg.get("caCert", "certs/cacert.pem")
        cert = self.tls_cfg.get("clientCert", "certs/device.crt")
        key = self.tls_cfg.get("clientKey", "certs/device.key")
        missing = [p for p in (ca, cert, key) if not Path(p).exists()]
        if missing:
            raise FileNotFoundError("mTLS 证书文件不存在: " + ", ".join(missing))
        self.logger.info("MQTT 使用 mTLS 证书连接")
        self.client.tls_set(ca_certs=ca, certfile=cert, keyfile=key, tls_version=ssl.PROTOCOL_TLS_CLIENT)
        if self.tls_cfg.get("insecureSkipVerify", True):
            self.client.tls_insecure_set(True)

    def _on_connect(self, client, userdata, flags, rc):
        """MQTT 连接回调。"""
        if rc == 0:
            self.connected = True
            self.logger.info("MQTT 连接成功")
            client.subscribe(f"device/{self.device_id}/command", qos=int(self.mqtt_cfg.get("qos", 1)))
            client.subscribe(f"device/{self.device_id}/ota/upgrade", qos=int(self.mqtt_cfg.get("qos", 1)))
        else:
            self.connected = False
            self.logger.error(f"MQTT 连接失败 rc={rc}")

    def _on_disconnect(self, client, userdata, rc):
        """MQTT 断开回调。"""
        self.connected = False
        self.logger.warn(f"MQTT 断开 rc={rc}")

    def _on_message(self, client, userdata, msg):
        """MQTT 消息回调。"""
        try:
            body = msg.payload.decode("utf-8")
            data = json.loads(body)
            self.logger.info(f"收到 Topic={msg.topic} Payload={body}")
            if self.command_handler:
                self.command_handler(data)
        except Exception as exc:
            self.logger.error(f"处理 MQTT 消息失败: {exc}")
