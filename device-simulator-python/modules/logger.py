# -*- coding: utf-8 -*-
"""日志工具。"""
from __future__ import annotations

import datetime
import threading


class DeviceLogger:
    """设备模拟器日志输出器。"""

    def __init__(self, device_id: str):
        self.device_id = device_id
        self._lock = threading.Lock()

    def info(self, message: str) -> None:
        """输出普通日志。"""
        self._print("INFO", message)

    def warn(self, message: str) -> None:
        """输出警告日志。"""
        self._print("WARN", message)

    def error(self, message: str) -> None:
        """输出错误日志。"""
        self._print("ERROR", message)

    def _print(self, level: str, message: str) -> None:
        now = datetime.datetime.now().strftime("%H:%M:%S")
        with self._lock:
            print(f"[{now}] [{level}] [{self.device_id}] {message}", flush=True)
