# Factory Tool Desktop

这是工厂产线使用的 Windows 桌面烧录工具，基于 Electron + Vue + pnpm。

## 已实现能力

- 串口读取硬件 ChipId / MAC，串口不可用时自动进入演示模式。
- 自动生成 SN / DeviceName / DeviceSecret。
- 调用后端 `/api/devices/register` 上传白名单，写入 `device` 和 `device_factory`。
- 调用后端 `/api/pki/issue` 签发 mTLS 设备证书。
- 写入设备 Flash / 安全芯片，真实设备可按 JSON 串口协议适配固件。
- 支持批量生产模式，例如 100 台一键上传白名单、签发证书、烧录、可选打印标签。
- 支持系统打印机列表、二维码标签打印、静默打印和预览。
- 支持导出批次 CSV、保存设备证书文本。

## 运行开发版

```bash
pnpm install
pnpm electron:dev
```

## 打包 Windows EXE

项目根目录执行：

```bat
scripts\build-factory-exe.cmd
```

生成文件：

```text
factory-tool-desktop\release\win-unpacked\Factory Tool.exe
```

## 串口协议建议

### 读取硬件

工具发送：

```json
{"cmd":"READ_HW"}
```

设备返回：

```json
{"chipId":"CHIP-001","mac":"AA:BB:CC:DD:00:01"}
```

### 写入身份

工具发送：

```json
{
  "cmd":"BURN_IDENTITY",
  "sn":"SN-001",
  "productKey":"learn-box",
  "deviceName":"SN-001",
  "deviceSecret":"...",
  "bootstrapUrl":"http://localhost:8080/api/bootstrap/config",
  "certSerial":"...",
  "secureElementType":"ATECC608A"
}
```

设备返回：

```text
OK
```

真实量产时，私钥应在 SE/TPM 内生成或写入安全区，不应明文长期保存在普通 Flash。
