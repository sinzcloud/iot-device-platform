# 已根据后端 Controller 扫描确认的接口映射

本文件由项目打包前扫描 `backend/src/main/java/com/sinz/iot/controller` 生成，用于约束 factory-tool、uni-app 和设备模拟器的调用路径。

## 设备生命周期

- `POST /api/devices/pcba/burn`：PCBA 烧录并进入白名单
- `POST /api/devices/register`：后台/工厂工具手工登记测试设备
- `POST /api/devices/activate`：设备首次激活
- `POST /api/devices/auth`：设备认证
- `POST /api/devices/online`：设备上线
- `POST /api/devices/heartbeat`：设备心跳
- `POST /api/devices/bind`：绑定用户
- `POST /api/devices/{sn}/shadow`：设备影子上报/更新
- `GET /api/devices`：设备列表
- `GET /api/devices/{sn}/audit`：设备审计日志

## Bootstrap

- `GET /api/bootstrap/configs?deviceId=SN`：设备拉取 MQTT/API/OTA 地址
- `POST /api/bootstrap/configs`：后台维护 Bootstrap 配置
- `GET /api/bootstrap/resolve?deviceId=SN`：解析配置

## 命令系统

- `POST /api/commands`：云端创建命令
- `GET /api/commands`：命令列表
- `GET /api/commands/pending/{sn}`：设备拉取待执行命令
- `POST /api/commands/{commandId}/sent`：标记命令已发送
- `POST /api/commands/report`：设备上报命令结果

## OTA

- `POST /api/ota/packages`：创建固件包
- `GET /api/ota/packages`：固件包列表
- `POST /api/ota/gray`：指定设备灰度
- `POST /api/ota/campaigns`：创建灰度活动
- `GET /api/ota/campaigns`：灰度活动列表
- `POST /api/ota/publish/{id}`：发布固件
- `POST /api/ota/rollback/{id}`：回滚固件
- `GET /api/ota/check/{sn}`：设备检查升级
- `POST /api/ota/report`：设备上报升级状态
- `POST /api/ota/firmware/sign`：固件签名
- `POST /api/ota/firmware/verify`：固件验签
- `GET /api/ota/tasks`：OTA 任务列表
- `GET /api/ota/stats`：OTA 统计

## PKI / mTLS

- `POST /api/pki/issue`：签发设备证书
- `POST /api/pki/verify`：验证设备证书
- `POST /api/pki/revoke`：吊销设备证书
- `GET /api/pki/device/{sn}`：查询设备证书
- `GET /api/pki/crl`：CRL
- `GET /api/pki/ca`：CA 证书

## 本次修复

- Python 模拟器激活路径：`/api/device/activate` → `/api/devices/activate`
- Python 模拟器激活签名字段：`sign` → `signature`
- Python 模拟器激活签名算法：HMAC timestamp → `SHA256(sn:deviceSecret:chipId).substring(0,16)`
- Python 模拟器 OTA 检查：`POST /api/ota/check` → `GET /api/ota/check/{sn}`
- Python 模拟器影子上报：补充 HTTP `POST /api/devices/{sn}/shadow`
- Python 模拟器命令处理：补充 HTTP 轮询 `/api/commands/pending/{sn}` 和结果上报 `/api/commands/report`
- Factory Tool Bootstrap 默认地址：`/api/bootstrap/config` → `/api/bootstrap/configs`
- Factory Tool 批量生产函数重复 `const no` 已修复。

## 工厂工具白名单/黑名单对齐说明

- 烧录按钮现在执行：本地写入 Flash/安全芯片模拟 → `POST /api/devices/register` 上传白名单。
- 单独上传白名单按钮：只调用 `POST /api/devices/register`。
- 拉黑当前 SN：调用 `POST /api/devices/blacklist`，会写入 `device_blacklist`。
- 解除拉黑：调用 `POST /api/devices/unblacklist/{sn}`。

如果设备模拟器激活时报“设备未进入出货白名单”，说明工厂工具没有成功调用 `/api/devices/register`，请查看工厂工具底部生产日志中的 HTTP 报错。
