# -*- coding: utf-8 -*-
"""真实 IoT 设备模拟器入口。"""
from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any, Dict

from modules.device_runtime import DeviceRuntime


def load_config(path: str) -> Dict[str, Any]:
    """加载设备配置文件。"""
    cfg_path = Path(path)
    if not cfg_path.exists():
        raise FileNotFoundError(f"配置文件不存在: {cfg_path}")
    return json.loads(cfg_path.read_text(encoding="utf-8"))


def main() -> int:
    """命令行入口。"""
    parser = argparse.ArgumentParser(description="Python 真实 IoT 设备模拟器")
    parser.add_argument("--config", default="config/device-SN-WEB-0001.json", help="设备配置文件路径")
    parser.add_argument("--device", default=None, help="覆盖配置中的 deviceId")
    parser.add_argument("--api", default=None, help="覆盖后端 API 地址，例如 http://localhost:8080")
    parser.add_argument("--tls", action="store_true", help="启用 mTLS，连接 MQTT 8883")
    parser.add_argument("--host", default=None, help="覆盖 MQTT Host")
    parser.add_argument("--port", type=int, default=None, help="覆盖 MQTT Port")
    parser.add_argument("--wait-provision", action="store_true", help="启动后先等待 App 通过 BLE 模拟写入 Wi-Fi，再访问后端")
    parser.add_argument("--ble-port", type=int, default=None, help="BLE 配网模拟端口，默认 19090")
    args = parser.parse_args()

    config = load_config(args.config)
    if args.device:
        config["deviceId"] = args.device
        config["deviceName"] = args.device
    if args.api:
        config["apiBase"] = args.api
    if args.tls:
        config.setdefault("mqtt", {})["useTls"] = True
        config["mqtt"]["port"] = 8883
    if args.host:
        config.setdefault("mqtt", {})["host"] = args.host
    if args.port:
        config.setdefault("mqtt", {})["port"] = args.port
    if args.wait_provision:
        config.setdefault("provisioning", {})["waitBeforeNetwork"] = True
    if args.ble_port:
        config.setdefault("provisioning", {})["blePort"] = args.ble_port

    runtime = DeviceRuntime(config)
    runtime.run()
    return 0


if __name__ == "__main__":
    sys.exit(main())
