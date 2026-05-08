# IoT Device Platform

企业级 IoT 设备平台示例工程，覆盖工厂烧录、设备激活、Bootstrap、MQTT 接入、设备影子、命令下发、OTA、BLE 配网模拟，以及 Web 管理端、UniApp 用户端、桌面工厂工具、Python/Go 设备模拟器的完整联调链路。

## 项目概览

这不是单一后端或前端仓库，而是一套可以串起来演示设备全生命周期的工程：

- `backend/`：Spring Boot 3 后端，负责设备管理、认证、PKI、命令、OTA、业务接口、EMQX HTTP Auth/ACL。
- `frontend/`：Vue 3 + Element Plus 管理后台，用于设备、影子、命令、OTA 等管理。
- `uniapp-iot-app/`：uni-app H5 用户端，提供注册登录、设备绑定、BLE 配网模拟、设备控制、影子和 OTA 页面。
- `factory-tool-desktop/`：Electron + Vue 工厂工具，用于产线烧录、白名单登记、签发证书、导出 `device-{sn}.json`。
- `device-simulator-python/`：Python 真实设备行为模拟器，支持激活、心跳、影子、命令 ACK、OTA、BLE 配网模拟、mTLS。
- `device-simulator-go/`：Go 批量设备模拟器，适合压测多设备长连接和心跳场景。
- `docker-compose.yml`：一键拉起 MySQL、Redis、EMQX、后端、管理前端。

## 核心能力

- 工厂侧：PCBA 烧录、设备白名单、SN/Secret 生成、mTLS 证书签发、导出设备身份 JSON。
- 设备侧：Bootstrap 动态配置、首次激活、MQTT 接入、心跳上报、影子同步、命令处理、OTA 升级。
- 安全侧：一机一密、ChipId 校验、设备黑名单、PKI、证书吊销、EMQX 8883 mTLS 接入。
- 用户侧：设备绑定、BLE 配网模拟、设备控制、设备状态查看、OTA 页面联动。
- 运维侧：Docker 化部署、健康检查、Prometheus 指标暴露、EMQX HTTP Auth/ACL。

## 架构与链路

```text
Factory Tool / 产线
  -> 注册设备、签发证书、写入身份

设备（Python / Go 模拟器）
  -> Bootstrap
  -> Activate
  -> MQTT / mTLS
  -> Heartbeat / Shadow / Command / OTA

App（uni-app H5）
  -> 注册登录
  -> 绑定设备
  -> BLE 配网模拟
  -> 控制设备

管理后台（Vue）
  -> 设备管理 / OTA / 命令 / 影子 / 审计

后端（Spring Boot）
  -> MySQL / Redis
  -> EMQX HTTP Auth & ACL
```

## 技术栈

- 后端：Java 17、Spring Boot 3.3.5、Spring Web、JPA、Redis、Actuator、Micrometer、Bouncy Castle
- 管理端：Vue 3、Vite、Element Plus、Axios、MQTT.js
- 工厂工具：Electron、Vue 3、Vite、serialport、electron-builder
- 用户端：uni-app、Vue 3、Pinia、Vite
- 设备模拟器：Python 3、Go 1.22+
- 基础设施：Docker Compose、MySQL 8.4、Redis 7.4、EMQX 5.8.4

## 运行环境

- Docker Desktop
- Node.js 18+
- pnpm 9+
- Java 17
- Python 3（Windows 建议使用 `py -3`）
- Go 1.22+（仅运行 Go 模拟器需要）
- OpenSSL（证书生成需要）

## 快速开始

### 1. 启动平台基础服务

```bat
scripts\start-all.cmd
```

脚本会自动确保 EMQX 服务端证书存在，再启动以下容器：

- MySQL：`3306`
- Redis：`6379`
- EMQX：`1883`、`8883`、`18083`
- Backend：`8080`
- Frontend：`80`

启动后可访问：

- 管理后台：`http://localhost`
- 后端健康检查：`http://localhost:8080/actuator/health`
- EMQX Dashboard：`http://localhost:18083`
  用户名：`admin`
  密码：`public123`

### 2. 使用工厂工具生成设备身份

```bat
scripts\open-factory-tool.cmd
```

如果未打包，脚本会自动构建 Windows EXE。产物位置：

- `factory-tool-desktop/release/win-unpacked/Factory Tool.exe`
- `factory-tool-desktop/release/Factory-Tool-Setup-*.exe`

推荐流程：

1. 读取或填写 `SN / ChipId / MAC`
2. 生成 `DeviceSecret`
3. 上传白名单到后端
4. 签发设备证书
5. 导出 `device-{sn}.json`

导出的 JSON 建议保存到：

```text
device-simulator-python/config/devices/device-{sn}.json
```

### 3. 启动设备模拟器

单设备：

```bat
scripts\run-python-device.cmd SN-WEB-0001
```

mTLS 模式：

```bat
scripts\run-python-device-mtls.cmd SN-WEB-0001
```

BLE 配网模拟模式：

```bat
scripts\run-python-device-ble.cmd SN-WEB-0001
```

批量设备：

```bat
scripts\run-go-devices.cmd
```

### 4. 启动用户 App

```bat
scripts\open-uniapp-h5.cmd
```

默认地址：

```text
http://localhost:5174
```

## 推荐联调顺序

1. `scripts\start-all.cmd`
2. `scripts\open-factory-tool.cmd`
3. 在工厂工具中登记设备并导出 `device-{sn}.json`
4. `scripts\run-python-device.cmd SN-xxx`
5. `scripts\open-uniapp-h5.cmd`
6. 打开 `http://localhost` 查看管理端中的设备、命令、影子、OTA 状态

如果要演示“未联网设备通过 App 配网后上线”的真实路径：

1. `scripts\start-all.cmd`
2. 工厂工具先把设备加入白名单
3. `scripts\run-python-device-ble.cmd SN-xxx`
4. `scripts\open-uniapp-h5.cmd`
5. 在 H5 页面通过本地 BLE 模拟地址写入 Wi-Fi
6. 设备继续执行 `Bootstrap -> Activate -> MQTT -> Heartbeat -> Shadow -> OTA`

## 目录说明

```text
backend/                   Spring Boot 后端
frontend/                  管理后台前端
factory-tool-desktop/      Electron 工厂工具
uniapp-iot-app/            uni-app H5 用户端
device-simulator-python/   Python 单设备/多设备模拟器
device-simulator-go/       Go 批量模拟器
docker/                    MySQL 初始化脚本、EMQX 证书
scripts/                   常用启动、打包、证书脚本
demo-portal/               本地说明入口页
```

## 常用脚本

- `scripts\start-all.cmd`：启动 Docker 服务并确保 EMQX 证书存在
- `scripts\stop-all.cmd`：停止 Docker 服务
- `scripts\ensure-emqx-certs.cmd`：生成 EMQX CA/服务端证书
- `scripts\generate-client-cert.cmd SN-WEB-0001`：生成设备客户端证书
- `scripts\build-factory-exe.cmd`：打包工厂工具 EXE
- `scripts\open-factory-tool.cmd`：打开工厂工具
- `scripts\open-uniapp-h5.cmd`：启动 uni-app H5
- `scripts\run-python-device.cmd SN-WEB-0001`：启动 Python 设备模拟器
- `scripts\run-python-device-mtls.cmd SN-WEB-0001`：以 mTLS 模式启动 Python 设备
- `scripts\run-python-device-ble.cmd SN-WEB-0001`：启动 BLE 配网模拟设备
- `scripts\run-go-devices.cmd`：启动 Go 批量模拟器
- `scripts\open-demo-portal.cmd`：打开本地说明入口

## 关键接口

已对照后端 Controller 确认的主要接口如下：

- 设备生命周期：`/api/devices/register`、`/api/devices/activate`、`/api/devices/heartbeat`、`/api/devices/{sn}/shadow`
- Bootstrap：`GET /api/bootstrap/configs?deviceId=SN`
- 命令系统：`/api/commands`、`/api/commands/pending/{sn}`、`/api/commands/report`
- OTA：`/api/ota/check/{sn}`、`/api/ota/report`、`/api/ota/packages`、`/api/ota/campaigns`
- PKI：`/api/pki/issue`、`/api/pki/revoke`、`/api/pki/device/{sn}`
- EMQX Hook：`/api/iot/emqx/auth`、`/api/iot/emqx/acl`

完整映射可见：`API_ENDPOINTS_VERIFIED.md`

## mTLS 与证书

EMQX 服务端证书位于：

```text
docker/emqx/certs/cacert.pem
docker/emqx/certs/cert.pem
docker/emqx/certs/key.pem
docker/emqx/certs/ca.key
```

设备客户端证书可通过脚本生成：

```bat
scripts\generate-client-cert.cmd SN-WEB-0001
```

EMQX 已启用 `8883` 双向 TLS，要求客户端携带由 CA 签发的设备证书。

## 设备全生命周期

```text
1. 工厂烧录 SN / Secret / ChipId / 证书
2. 设备进入白名单
3. App 绑定或配网
4. 设备请求 Bootstrap
5. 设备首次激活
6. 设备连接 MQTT / mTLS
7. 上报心跳和影子
8. 云端下发命令
9. 设备执行 OTA
10. 运维侧执行黑名单或证书吊销
```

## 仓库内补充文档

- `IoT Device Platform 企业级安全版 + 真实三端工程.md`：当前版本总说明
- `整套项目级别的完整说明.md`：IoT 关键概念和链路说明
- `API_ENDPOINTS_VERIFIED.md`：后端接口核对结果
- `BLE_PROVISIONING_SIMULATION.md`：BLE 配网模拟说明
- `FACTORY_DEVICE_JSON_EXPORT.md`：工厂工具导出设备 JSON 说明
- `环境配置.md`：本地环境安装说明

## 开发说明

- `backend/` 使用 `application.yml` 读取 `MYSQL_URL`、`REDIS_HOST`、`APP_PKI_CA_CERT_FILE` 等环境变量。
- `frontend/` 与 `uniapp-iot-app/` 默认使用 pnpm 管理依赖。
- `factory-tool-desktop/` 已包含 Electron 打包配置，支持直接输出 Windows 安装包。
- `device-simulator-python/` 默认按 `username=deviceId`、`password=sha256(deviceSecret)` 规则接入 MQTT。

## 当前适用场景

这套仓库适合用于：

- IoT 平台方案演示
- 设备接入链路 PoC
- 产线烧录和白名单流程验证
- App / 后端 / 设备三端联调
- OTA、影子、命令系统教学或面试展示
