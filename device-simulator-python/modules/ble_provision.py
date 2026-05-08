# -*- coding: utf-8 -*-
"""BLE 配网模拟器。

真实设备在未配网前不能访问云端接口；手机 App 通过 BLE 把 Wi-Fi 信息写入设备。
在本地演示环境中，本模块用一个仅监听 127.0.0.1 的 HTTP 小服务模拟 BLE GATT 写入：
- App/H5 调用 http://127.0.0.1:19090/ble/provision
- Python 设备模拟器收到 SSID/密码后，才开始 Bootstrap、激活和 MQTT 上线

注意：这里不是云端接口，不代表设备未联网时访问服务器，只是用 localhost HTTP 模拟手机和设备之间的 BLE 通道。
"""
from __future__ import annotations

import json
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Dict, Optional


class BleProvisionState:
    """保存 BLE 配网状态。"""

    def __init__(self, device_id: str):
        self.device_id = device_id
        self.event = threading.Event()
        self.payload: Optional[Dict[str, Any]] = None
        self.started_at = time.time()

    def complete(self, payload: Dict[str, Any]) -> None:
        """标记已收到 App 写入的 Wi-Fi 配置。"""
        self.payload = payload
        self.event.set()


class BleProvisionServer:
    """本地 BLE 配网模拟服务。"""

    def __init__(self, device_id: str, host: str, port: int, logger):
        self.device_id = device_id
        self.host = host
        self.port = port
        self.logger = logger
        self.state = BleProvisionState(device_id)
        self._server: Optional[ThreadingHTTPServer] = None
        self._thread: Optional[threading.Thread] = None

    def start(self) -> None:
        """启动本地 BLE 模拟监听。"""
        state = self.state
        device_id = self.device_id
        logger = self.logger

        class Handler(BaseHTTPRequestHandler):
            """处理 App 写入的 BLE 配网请求。"""

            def _send_json(self, status: int, body: Dict[str, Any]) -> None:
                self.send_response(status)
                self.send_header("Content-Type", "application/json; charset=utf-8")
                self.send_header("Access-Control-Allow-Origin", "*")
                self.send_header("Access-Control-Allow-Methods", "GET,POST,OPTIONS")
                self.send_header("Access-Control-Allow-Headers", "Content-Type")
                self.end_headers()
                self.wfile.write(json.dumps(body, ensure_ascii=False).encode("utf-8"))

            def do_OPTIONS(self) -> None:  # noqa: N802
                self._send_json(200, {"code": 0, "message": "OK"})

            def do_GET(self) -> None:  # noqa: N802
                if self.path.startswith("/ble/status"):
                    self._send_json(
                        200,
                        {
                            "code": 0,
                            "message": "OK",
                            "data": {
                                "deviceId": device_id,
                                "provisioned": state.event.is_set(),
                                "waitingSeconds": int(time.time() - state.started_at),
                            },
                        },
                    )
                    return
                self._send_json(404, {"code": 404, "message": "Not Found", "data": None})

            def do_POST(self) -> None:  # noqa: N802
                if not self.path.startswith("/ble/provision"):
                    self._send_json(404, {"code": 404, "message": "Not Found", "data": None})
                    return
                try:
                    length = int(self.headers.get("Content-Length", "0"))
                    raw = self.rfile.read(length).decode("utf-8")
                    payload = json.loads(raw or "{}")
                    request_device_id = payload.get("deviceId") or payload.get("sn")
                    if request_device_id and request_device_id != device_id:
                        self._send_json(
                            400,
                            {
                                "code": 400,
                                "message": f"设备不匹配，当前模拟器是 {device_id}，收到 {request_device_id}",
                                "data": None,
                            },
                        )
                        return
                    if not payload.get("ssid"):
                        self._send_json(400, {"code": 400, "message": "缺少 Wi-Fi SSID", "data": None})
                        return
                    state.complete(payload)
                    logger.info(f"BLE 配网写入成功: ssid={payload.get('ssid')}")
                    self._send_json(200, {"code": 0, "message": "BLE 配网成功，设备即将联网", "data": payload})
                except Exception as exc:  # pragma: no cover - 演示工具兜底
                    self._send_json(500, {"code": 500, "message": str(exc), "data": None})

            def log_message(self, fmt: str, *args: Any) -> None:
                # 禁用 BaseHTTPRequestHandler 默认日志，统一走设备日志。
                return

        self._server = ThreadingHTTPServer((self.host, self.port), Handler)
        self._thread = threading.Thread(target=self._server.serve_forever, daemon=True)
        self._thread.start()
        self.logger.info(f"BLE 配网模拟已启动: http://{self.host}:{self.port}/ble/provision")

    def wait_for_provision(self, timeout_seconds: int = 0) -> Dict[str, Any]:
        """等待 App 通过 BLE 写入 Wi-Fi 配置。timeout_seconds=0 表示一直等待。"""
        self.logger.info("设备当前未联网，等待 App 通过 BLE 写入 Wi-Fi 配置...")
        ok = self.state.event.wait(timeout=None if timeout_seconds <= 0 else timeout_seconds)
        if not ok:
            raise TimeoutError("等待 BLE 配网超时")
        return self.state.payload or {}

    def stop(self) -> None:
        """停止本地 BLE 模拟监听。"""
        if self._server:
            self._server.shutdown()
            self._server.server_close()
            self._server = None
