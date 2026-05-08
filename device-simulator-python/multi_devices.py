# -*- coding: utf-8 -*-
"""多设备并发模拟入口。"""
from __future__ import annotations

import argparse
import copy
import json
import threading
import time
from pathlib import Path

from modules.device_runtime import DeviceRuntime


def run_one(base_config: dict, index: int, prefix: str) -> None:
    """启动单台设备线程。"""
    cfg = copy.deepcopy(base_config)
    device_id = f"{prefix}-{index:04d}"
    cfg["deviceId"] = device_id
    cfg["deviceName"] = device_id
    cfg["chipId"] = f"CHIP-{prefix}-{index:04d}"
    runtime = DeviceRuntime(cfg)
    runtime.run()


def main() -> int:
    """命令行入口。"""
    parser = argparse.ArgumentParser(description="多设备并发模拟")
    parser.add_argument("--config", default="config/device-SN-WEB-0001.json")
    parser.add_argument("--count", type=int, default=10)
    parser.add_argument("--prefix", default="SN-PY")
    args = parser.parse_args()

    base_config = json.loads(Path(args.config).read_text(encoding="utf-8"))
    for i in range(1, args.count + 1):
        threading.Thread(target=run_one, args=(base_config, i, args.prefix), daemon=True).start()
        time.sleep(0.2)
    while True:
        time.sleep(60)


if __name__ == "__main__":
    raise SystemExit(main())
