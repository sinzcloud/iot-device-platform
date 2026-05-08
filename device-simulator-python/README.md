# Python 真实 IoT 设备模拟器

这个模拟器用于模拟真实硬件设备，支持：

- 读取本地设备身份：SN、ProductKey、DeviceName、DeviceSecret、ChipId、证书
- Bootstrap 拉配置：默认调用 `/api/bootstrap/configs`
- 首次激活：默认调用 `/api/devices/activate`
- MQTT username/password 连接
- MQTT mTLS 证书连接 8883
- 上线、心跳、影子上报
- 云端命令订阅与 ACK
- OTA 检查、下载、SHA256 校验、RSA 验签、状态上报
- 异常模拟：掉线、重连、OTA 失败、网络延迟
- 多设备并发模拟

## 1. 安装依赖

```bat
cd device-simulator-python
py -3 -m pip install -r requirements.txt --proxy=""
```

如果你的系统启用了 SOCKS 代理并报 `Missing dependencies for SOCKS support`：

```bat
py -3 -m pip install pysocks
```

## 2. 单设备启动

```bat
scripts\run-python-device.cmd
```

或者：

```bat
py -3 simulator.py --config config\device-SN-WEB-0001.json
```

## 3. mTLS 模式启动

确保 `certs/` 目录存在：

```text
certs/cacert.pem
certs/device.crt
certs/device.key
```

运行：

```bat
scripts\run-python-device-mtls.cmd
```

## 4. 多设备并发

```bat
scripts\run-multi-devices.cmd 100
```

## 5. 对接后端接口

默认路径：

```text
GET  /api/bootstrap/configs?deviceId=SN-WEB-0001
POST /api/devices/activate
GET  /api/ota/check/{sn}
POST /api/ota/report
```

如果你的后端路径不同，修改：

```text
config/device-SN-WEB-0001.json
```

中的：

```json
"apiPaths": {
  "bootstrap": "/api/bootstrap/configs",
  "activate": "/api/devices/activate",
  "otaCheck": "/api/ota/check/{sn}",
  "otaReport": "/api/ota/report"
}
```

## 6. MQTT 认证规则

默认：

```text
username = deviceId
password = sha256(deviceSecret)
```

如果后端 EMQX Auth 使用原始 secret，可以改：

```json
"passwordMode": "rawSecret"
```

## 7. 成功日志

```text
Bootstrap 响应: HTTP 200 {"code":0,...}
首次激活响应: HTTP 200 {"code":0,...}
MQTT 连接成功
心跳已上报
影子 reported 已上报
```
