const { app, BrowserWindow, ipcMain, Menu, dialog, shell } = require('electron');
const path = require('path');
const fs = require('fs');

let SerialPortClass = null;
try {
  SerialPortClass = require('serialport').SerialPort;
} catch (error) {
  console.warn('[Factory Tool] serialport is unavailable, fallback to simulation mode:', error.message);
}

let QRCode = null;
try {
  QRCode = require('qrcode');
} catch (error) {
  console.warn('[Factory Tool] qrcode is unavailable:', error.message);
}

function createWindow() {
  const win = new BrowserWindow({
    width: 1320,
    height: 860,
    minWidth: 1100,
    minHeight: 720,
    title: 'Factory Tool',
    backgroundColor: '#f5f7fb',
    webPreferences: {
      nodeIntegration: false,
      contextIsolation: true,
      preload: path.join(__dirname, 'preload.js')
    }
  });

  Menu.setApplicationMenu(null);

  if (app.isPackaged) {
    const indexPath = path.join(app.getAppPath(), 'dist', 'index.html');
    win.loadFile(indexPath);
  } else {
    win.loadURL(process.env.VITE_DEV_SERVER_URL || 'http://localhost:5173');
  }

  win.webContents.on('did-fail-load', (_event, errorCode, errorDescription, validatedURL) => {
    console.error('[Factory Tool] failed to load:', errorCode, errorDescription, validatedURL);
  });
}

function randomMac() {
  const hex = () => Math.floor(Math.random() * 256).toString(16).padStart(2, '0').toUpperCase();
  return `AA:BB:${hex()}:${hex()}:${hex()}:${hex()}`;
}

function serialWriteAndRead({ port, baudRate = 115200, command, timeoutMs = 3500 }) {
  return new Promise((resolve) => {
    if (!SerialPortClass || !port) {
      resolve({ ok: true, simulated: true, message: '未选择串口或 serialport 不可用，已使用模拟模式' });
      return;
    }

    const sp = new SerialPortClass({ path: port, baudRate, autoOpen: false });
    let buffer = '';
    const timer = setTimeout(() => {
      try { sp.close(); } catch (_) {}
      resolve({ ok: true, timeout: true, raw: buffer, message: '串口无返回，已按演示模式继续' });
    }, timeoutMs);

    sp.open((openError) => {
      if (openError) {
        clearTimeout(timer);
        resolve({ ok: true, fallback: true, message: `串口打开失败，已使用模拟模式：${openError.message}` });
        return;
      }

      sp.on('data', (chunk) => {
        buffer += chunk.toString('utf8');
        if (buffer.includes('\n') || buffer.includes('OK')) {
          clearTimeout(timer);
          try { sp.close(); } catch (_) {}
          resolve({ ok: true, raw: buffer.trim(), message: '串口命令执行完成' });
        }
      });

      sp.write(`${command}\n`, (writeError) => {
        if (writeError) {
          clearTimeout(timer);
          try { sp.close(); } catch (_) {}
          resolve({ ok: true, fallback: true, message: `串口写入失败，已使用模拟模式：${writeError.message}` });
        }
      });
    });
  });
}

ipcMain.handle('serial:list', async () => {
  try {
    if (!SerialPortClass) {
      return [
        { path: 'SIM-COM1', friendlyName: '模拟串口 1' },
        { path: 'SIM-COM2', friendlyName: '模拟串口 2' }
      ];
    }
    const ports = await SerialPortClass.list();
    return ports.length ? ports : [{ path: 'SIM-COM1', friendlyName: '模拟串口 1' }];
  } catch (error) {
    return [{ path: 'SIM-COM1', friendlyName: '模拟串口 1' }];
  }
});

ipcMain.handle('hardware:read', async (_event, payload = {}) => {
  const command = JSON.stringify({ cmd: 'READ_HW' });
  const result = await serialWriteAndRead({ port: payload.port, baudRate: payload.baudRate, command });
  // 真实设备建议返回：{"chipId":"...","mac":"..."}
  try {
    const parsed = result.raw ? JSON.parse(result.raw) : null;
    if (parsed && parsed.chipId && parsed.mac) {
      return { ...parsed, source: 'serial', message: result.message };
    }
  } catch (_) {}
  return {
    chipId: `CHIP-${Date.now()}`,
    mac: randomMac(),
    source: 'simulation',
    message: result.message || '已生成模拟 ChipId / MAC'
  };
});

ipcMain.handle('hardware:burn', async (_event, payload) => {
  const command = JSON.stringify({
    cmd: 'BURN_IDENTITY',
    sn: payload.sn,
    productKey: payload.productKey,
    deviceName: payload.deviceName,
    deviceSecret: payload.deviceSecret,
    bootstrapUrl: payload.bootstrapUrl,
    certSerial: payload.certSerial || '',
    secureElementType: payload.secureElementType || 'SOFTWARE_DEMO'
  });
  const result = await serialWriteAndRead({ port: payload.port, baudRate: payload.baudRate, command, timeoutMs: 5000 });
  return {
    ok: true,
    message: result.message || '身份信息已写入设备 Flash / 安全芯片（演示模式）',
    serialResult: result,
    payload
  };
});

ipcMain.handle('printer:list', async (event) => {
  try {
    return await event.sender.getPrintersAsync();
  } catch (error) {
    return [];
  }
});

ipcMain.handle('label:print', async (_event, payload) => {
  const qrText = payload.qr || payload.sn;
  const qrDataUrl = QRCode
    ? await QRCode.toDataURL(qrText, { width: 180, margin: 1 })
    : `https://api.qrserver.com/v1/create-qr-code/?size=180x180&data=${encodeURIComponent(qrText)}`;

  const labelHtml = `
<!doctype html>
<html>
<head>
  <meta charset="utf-8" />
  <style>
    body { margin: 0; font-family: Arial, "Microsoft YaHei", sans-serif; }
    .label { width: 58mm; height: 40mm; box-sizing: border-box; padding: 3mm; display: flex; gap: 3mm; border: 1px dashed #999; }
    .qr { width: 22mm; height: 22mm; }
    .info { font-size: 9px; line-height: 1.45; word-break: break-all; }
    .title { font-size: 12px; font-weight: 700; margin-bottom: 2mm; }
  </style>
</head>
<body>
  <div class="label">
    <img class="qr" src="${qrDataUrl}" />
    <div class="info">
      <div class="title">IoT Device</div>
      <div>SN: ${payload.sn || ''}</div>
      <div>PK: ${payload.productKey || ''}</div>
      <div>Model: ${payload.model || ''}</div>
      <div>Batch: ${payload.batchNo || ''}</div>
    </div>
  </div>
</body>
</html>`;

  const printWindow = new BrowserWindow({ width: 420, height: 320, show: Boolean(payload.preview) });
  await printWindow.loadURL('data:text/html;charset=utf-8,' + encodeURIComponent(labelHtml));

  const printOptions = {
    silent: Boolean(payload.silent && payload.printerName),
    deviceName: payload.printerName || undefined,
    printBackground: true,
    margins: { marginType: 'none' }
  };

  return new Promise((resolve) => {
    printWindow.webContents.print(printOptions, (success, failureReason) => {
      if (!payload.preview) {
        printWindow.close();
      }
      resolve({ ok: success, message: success ? '标签已发送到打印机' : `打印失败：${failureReason || '未知错误'}` });
    });
  });
});

ipcMain.handle('file:saveText', async (_event, payload) => {
  const result = await dialog.showSaveDialog({
    title: payload.title || '保存文件',
    defaultPath: payload.defaultPath || 'device.txt',
    filters: payload.filters || [{ name: 'Text', extensions: ['txt'] }]
  });
  if (result.canceled || !result.filePath) {
    return { ok: false, message: '用户取消保存' };
  }
  fs.writeFileSync(result.filePath, payload.content || '', 'utf8');
  return { ok: true, path: result.filePath };
});

ipcMain.handle('shell:openExternal', async (_event, url) => {
  await shell.openExternal(url);
  return { ok: true };
});

app.whenReady().then(createWindow);

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});

app.on('activate', () => {
  if (BrowserWindow.getAllWindows().length === 0) createWindow();
});
