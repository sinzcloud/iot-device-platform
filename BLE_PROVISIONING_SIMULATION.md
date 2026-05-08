# BLE 配网模拟说明

## 真实逻辑

未配网设备没有网络，不能请求后端接口。真实蓝牙配网链路是：

```text
设备未联网，开启 BLE 广播
        ↑ BLE
手机 App 已联网，扫描并连接设备
        ↓ BLE 写入
Wi-Fi SSID / 密码
        ↓
设备连接 Wi-Fi
        ↓
设备 Bootstrap / 激活 / MQTT 上线
```

## 本项目如何模拟

为了不依赖真实 BLE 硬件，本项目用本机 `127.0.0.1` HTTP 小服务模拟 BLE GATT 写入：

```text
Python 设备模拟器启动后，不访问后端，只监听：
http://127.0.0.1:19090/ble/provision

uni-app H5 点击“通过 BLE 写入 Wi-Fi”时，请求这个本地地址。
设备收到 Wi-Fi 后才开始访问后端和连接 MQTT。
```

这个本地地址不是云端接口，只是模拟“手机和设备之间的蓝牙通道”。

## 运行步骤

1. 启动后端、EMQX、MySQL：

```bat
scripts\start-all.cmd
```

2. 工厂工具先烧录并上传白名单，确保 `device` 和 `device_factory` 中都有设备。

3. 启动未联网设备，等待 BLE 配网：

```bat
scripts\run-python-device-ble.cmd SN-WEB-0001
```

日志应该显示：

```text
BLE 配网模拟已启动: http://127.0.0.1:19090/ble/provision
设备当前未联网，等待 App 通过 BLE 写入 Wi-Fi 配置...
```

4. 启动 uni-app：

```bat
scripts\open-uniapp-h5.cmd
```

5. 在 App 中添加设备，进入配网页面，点击“通过 BLE 写入 Wi-Fi”。

6. 设备模拟器收到 Wi-Fi 后，会继续：

```text
Bootstrap → 首次激活 → MQTT 连接 → 心跳 → 影子 → OTA
```

## 多设备端口

如果同时模拟多台设备，第二台可以换 BLE 端口：

```bat
scripts\run-python-device-ble.cmd SN100002 19091
```

App 配网页面中的 BLE 地址对应改为：

```text
http://127.0.0.1:19091/ble/provision
```
