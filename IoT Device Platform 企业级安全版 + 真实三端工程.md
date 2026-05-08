# IoT Device Platform 企业级安全版 + 真实三端工程

本版本删除了旧的 HTML 模拟器，只保留更接近真实场景的工程：

- `factory-tool-desktop/`：工厂烧录工具，Electron + Vue，可打包 Windows EXE。
- `uniapp-iot-app/`：用户侧 IoT App，uni-app H5。
- `device-simulator-python/`：Python 单设备真实行为模拟器，统一使用 `py -3`。
- `device-simulator-go/`：Go 批量设备模拟器。
- `backend/`：Spring Boot 3 IoT 后端。
- `frontend/`：管理后台前端。
- `docker-compose.yml`：MySQL、Redis、EMQX、后端、管理前端。

## 一、有效脚本清单

```text
scripts/start-all.cmd              启动 Docker 服务：backend/mysql/redis/emqx/frontend
scripts/stop-all.cmd               停止 Docker 服务
scripts/ensure-emqx-certs.cmd      如果 EMQX mTLS 服务端证书缺失，自动生成
scripts/generate-client-cert.cmd   生成设备客户端证书
scripts/build-factory-exe.cmd      打包工厂工具 Windows EXE
scripts/open-factory-tool.cmd      打开 Factory Tool EXE；如果不存在则先打包
scripts/open-uniapp-h5.cmd         启动 uni-app H5
scripts/run-python-device.cmd      启动 Python 真实设备模拟器，使用 py -3
scripts/run-go-devices.cmd         启动 Go 批量设备模拟器
scripts/open-demo-portal.cmd       打开本地说明入口
scripts/list-scripts.cmd           查看有效脚本
```

已删除旧脚本：

```text
open-app-simulator.cmd
open-web-simulator.cmd
open-factory-simulator.cmd
start-simulator.cmd
run-mtls-simulator.cmd
```

## 二、完整运行顺序

### 1. 启动平台服务

```bat
scripts\start-all.cmd
```

启动前会自动执行：

```bat
scripts\ensure-emqx-certs.cmd
```

如果 `docker/emqx/certs/key.pem`、`cert.pem`、`cacert.pem`、`ca.key` 缺失，会自动生成，不再临时关闭 mTLS。

成功后访问：

```text
后端健康：http://localhost:8080/actuator/health
EMQX：http://localhost:18083  admin/public123
管理后台：http://localhost
```

### 2. 打包并启动工厂工具 EXE

```bat
scripts\open-factory-tool.cmd
```

如果 EXE 不存在，脚本会自动调用：

```bat
scripts\build-factory-exe.cmd
```

生成位置：

```text
factory-tool-desktop/release/win-unpacked/Factory Tool.exe
factory-tool-desktop/release/Factory-Tool-Setup-*.exe
```

工厂工具流程：

```text
读取硬件 ChipId / MAC
    ↓
生成 SN / DeviceSecret / 证书
    ↓
写入设备 Flash / 安全芯片
    ↓
调用云端 API
    ↓
写入 device_factory
    ↓
打印二维码标签
```

### 3. 启动真实设备模拟器

Python 单设备：

```bat
scripts\run-python-device.cmd
```

脚本会：

```text
检查后端
检查/生成 EMQX mTLS 服务端证书
检查/生成客户端证书
使用 py -3 安装依赖
启动 device-simulator-python/simulator.py
```

Go 批量设备：

```bat
scripts\run-go-devices.cmd
```

### 4. 启动 uni-app 用户 App

```bat
scripts\open-uniapp-h5.cmd
```

默认地址：

```text
http://localhost:5174
```

App 功能：注册登录、扫码绑定、模拟配网、设备控制、影子状态展示、OTA 升级。

## 三、mTLS 证书说明

EMQX 服务端证书路径：

```text
docker/emqx/certs/key.pem
docker/emqx/certs/cert.pem
docker/emqx/certs/cacert.pem
docker/emqx/certs/ca.key
```

客户端证书路径：

```text
certs/ca.crt
certs/client.crt
certs/client.key
```

生成指定设备证书：

```bat
scripts\generate-client-cert.cmd SN-WEB-0001
```

## 四、环境要求

```text
Docker Desktop
Node.js 18+
pnpm
Python 3，Windows 使用 py -3
Go 1.22+（仅 Go 批量模拟器需要）
OpenSSL（用于证书生成）
```

安装 pnpm：

```bat
npm i -g pnpm
```

检查 Python 3：

```bat
py -3 --version
```

## Factory Tool 产线增强说明

新版 `factory-tool-desktop` 已打通真实工厂流程：

```text
串口读取硬件 ChipId / MAC
  ↓
生成 SN / DeviceSecret
  ↓
调用 /api/devices/register 上传白名单
  ↓
调用 /api/pki/issue 签发设备 mTLS 证书
  ↓
通过串口写入设备 Flash / 安全芯片
  ↓
打印二维码标签
```

打包 Windows EXE：

```bat
scripts\build-factory-exe.cmd
```

打开工厂工具：

```bat
scripts\open-factory-tool.cmd
```

## Python 真实设备模拟器（已集成完整源码）

目录：`device-simulator-python/`

默认对接后端接口：

- Bootstrap：`GET /api/bootstrap/configs?deviceId=xxx`
- 激活：`POST /api/device/activate`
- OTA 检查：`POST /api/ota/check`
- OTA 上报：`POST /api/ota/report`

运行普通 username/password MQTT：

```bat
scripts\run-python-device.cmd SN-WEB-0001
```

运行 mTLS MQTT 8883：

```bat
scripts\run-python-device-mtls.cmd SN-WEB-0001
```

模拟器能力：Bootstrap、首次激活、MQTT 连接、心跳、影子上报、命令 ACK、OTA 下载/校验/验签/上报、掉线/重连异常、多设备并发基础支持。

## BLE 配网模拟

本项目已支持“设备未联网 → App 通过 BLE 写入 Wi-Fi → 设备联网后再访问云端”的模拟流程。

运行：

```bat
scripts\run-python-device-ble.cmd SN-WEB-0001
scripts\open-uniapp-h5.cmd
```

说明见：`BLE_PROVISIONING_SIMULATION.md`


## Factory Tool 导出设备配置

Factory Tool 已新增【下载 device-{sn}.json】功能。烧录/上传白名单后，可导出 Python 真实设备模拟器使用的配置文件。

建议保存到：

```text
device-simulator-python/config/devices/device-{sn}.json
```

详细说明见：`FACTORY_DEVICE_JSON_EXPORT.md`。
