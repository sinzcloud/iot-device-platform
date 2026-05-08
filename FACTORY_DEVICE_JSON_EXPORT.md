# Factory Tool 下载 device-{sn}.json 功能

Factory Tool 新增【下载 device-{sn}.json】按钮，用于把当前烧录设备的身份信息导出为 Python 设备模拟器可直接使用的配置文件。

## 导出内容

配置文件包含：

- `deviceId / sn`
- `productKey`
- `deviceName`
- `deviceSecret`（原始密钥，不是 `secret_hash`）
- `chipId`
- `mac`
- 固件版本、批次、型号、地区
- 后端地址 `apiBase`
- Bootstrap / 激活 / 影子 / 命令 / OTA 接口路径
- MQTT username/password 模式配置
- mTLS 证书路径配置
- BLE 配网模拟配置

## 使用方法

1. 打开 Factory Tool。
2. 读取硬件或手动填写 `SN / ChipId / MAC`。
3. 生成身份并上传白名单。
4. 点击【下载 device-{sn}.json】。
5. 保存到：

```text
device-simulator-python/config/devices/device-{sn}.json
```

例如：

```text
device-simulator-python/config/devices/device-SN100002.json
```

然后运行：

```bat
scripts\run-python-device.cmd SN100002
```

BLE 配网模式：

```bat
scripts\run-python-device-ble.cmd SN100002
```

mTLS 模式：

```bat
scripts\run-python-device-mtls.cmd SN100002
```

## 注意

`deviceSecret` 必须是原始密钥，不能填 `secret_hash`。`chipId` 必须和数据库 `device / device_factory` 表一致，否则激活会失败或被识别为克隆设备。
