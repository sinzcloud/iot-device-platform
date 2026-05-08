<template>
  <div class="page">
    <div class="header">
      <div>
        <h1>工厂烧录工具 Factory Tool Desktop</h1>
        <p>串口读取硬件 → 生成身份/证书 → 写入 Flash/安全芯片 → 上传白名单 → 打印二维码标签</p>
      </div>
      <el-tag type="success" size="large">Windows 产线工具</el-tag>
    </div>

    <el-steps :active="active" finish-status="success" simple>
      <el-step title="读取硬件" />
      <el-step title="生成身份" />
      <el-step title="签发证书" />
      <el-step title="烧录" />
      <el-step title="上传白名单" />
      <el-step title="打印标签" />
    </el-steps>

    <el-row :gutter="18" class="layout">
      <el-col :span="15">
        <el-card class="card">
          <template #header>
            <div class="card-title">单台烧录</div>
          </template>

          <el-form label-width="145px">
            <el-form-item label="后端 API 地址">
              <el-input v-model="settings.apiBase" placeholder="http://localhost:8080" />
            </el-form-item>

            <el-form-item label="串口">
              <div class="inline-row">
                <el-select v-model="form.port" placeholder="选择串口" class="w260">
                  <el-option
                    v-for="p in ports"
                    :key="p.path"
                    :label="p.friendlyName ? `${p.path} - ${p.friendlyName}` : p.path"
                    :value="p.path"
                  />
                </el-select>
                <el-input-number v-model="form.baudRate" :min="9600" :max="921600" :step="9600" />
                <el-button @click="loadPorts">刷新串口</el-button>
                <el-button type="primary" @click="readHardware">读取 ChipId / MAC</el-button>
              </div>
            </el-form-item>

            <el-form-item label="ProductKey">
              <el-input v-model="form.productKey" />
            </el-form-item>

            <el-form-item label="SN">
              <div class="inline-row full">
                <el-input v-model="form.sn" />
                <el-button @click="generateSn">生成 SN</el-button>
              </div>
            </el-form-item>

            <el-form-item label="DeviceName">
              <el-input v-model="form.deviceName" />
            </el-form-item>

            <el-form-item label="DeviceSecret">
              <div class="inline-row full">
                <el-input v-model="form.deviceSecret" show-password />
                <el-button @click="generateSecret">生成密钥</el-button>
              </div>
            </el-form-item>

            <el-form-item label="ChipId">
              <el-input v-model="form.chipId" />
            </el-form-item>

            <el-form-item label="MAC">
              <el-input v-model="form.mac" />
            </el-form-item>

            <el-form-item label="批次/型号/地区">
              <div class="inline-row full">
                <el-input v-model="form.batchNo" placeholder="批次" />
                <el-input v-model="form.model" placeholder="型号" />
                <el-input v-model="form.region" placeholder="地区" />
              </div>
            </el-form-item>

            <el-form-item label="固件/Bootstrap">
              <div class="inline-row full">
                <el-input v-model="form.firmwareVersion" placeholder="固件版本" />
                <el-input v-model="form.bootstrapUrl" placeholder="Bootstrap 地址" />
              </div>
            </el-form-item>

            <el-form-item label="安全芯片类型">
              <el-select v-model="form.secureElementType" class="w260">
                <el-option label="软件演示 SOFTWARE_DEMO" value="SOFTWARE_DEMO" />
                <el-option label="ATECC608A" value="ATECC608A" />
                <el-option label="TPM 2.0" value="TPM2" />
              </el-select>
            </el-form-item>

            <el-form-item label="证书序列号">
              <el-input v-model="form.certSerial" readonly placeholder="签发后自动填入" />
            </el-form-item>

            <el-form-item label="打印机">
              <div class="inline-row full">
                <el-select v-model="settings.printerName" placeholder="选择打印机，可为空弹出系统窗口" class="w360">
                  <el-option
                    v-for="p in printers"
                    :key="p.name"
                    :label="p.displayName || p.name"
                    :value="p.name"
                  />
                </el-select>
                <el-checkbox v-model="settings.silentPrint">静默打印</el-checkbox>
                <el-checkbox v-model="settings.printPreview">显示预览</el-checkbox>
                <el-button @click="loadPrinters">刷新打印机</el-button>
              </div>
            </el-form-item>
          </el-form>

          <div class="actions">
            <el-button @click="generateIdentity">生成身份</el-button>
            <el-button type="primary" @click="issueCert">签发 mTLS 证书</el-button>
            <el-button type="warning" @click="burn">写入 Flash / 安全芯片 + 上传白名单</el-button>
            <el-button type="success" @click="uploadWhitelist">单独上传白名单</el-button>
            <el-button type="info" @click="downloadDeviceJson">下载 device-{sn}.json</el-button>
            <el-button type="primary" @click="printLabel">打印二维码标签</el-button>
            <el-button type="danger" @click="oneClickSingle">一键单台流程</el-button>
          </div>

          <el-divider content-position="left">设备拉黑 / 吊销测试</el-divider>
          <el-form label-width="145px">
            <el-form-item label="拉黑原因">
              <div class="inline-row full">
                <el-input v-model="settings.blacklistReason" placeholder="例如：疑似克隆设备 / 证书泄露 / 产测异常" />
                <el-button type="danger" @click="blacklistDevice">拉黑当前 SN</el-button>
                <el-button @click="unblacklistDevice">解除拉黑</el-button>
              </div>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="9">
        <el-card class="card">
          <template #header>
            <div class="card-title">批量生产模式</div>
          </template>
          <el-form label-width="120px">
            <el-form-item label="数量">
              <el-input-number v-model="batch.count" :min="1" :max="1000" />
            </el-form-item>
            <el-form-item label="SN前缀">
              <el-input v-model="batch.prefix" />
            </el-form-item>
            <el-form-item label="起始序号">
              <el-input-number v-model="batch.startNo" :min="1" />
            </el-form-item>
            <el-form-item label="自动打印">
              <el-switch v-model="batch.autoPrint" />
            </el-form-item>
          </el-form>
          <div class="actions compact">
            <el-button type="danger" @click="runBatch">一键生产 {{ batch.count }} 台</el-button>
            <el-button @click="exportBatchCsv">导出批次 CSV</el-button>
          </div>
          <el-progress :percentage="batchProgress" class="progress" />

          <el-table :data="batchRows" height="330" size="small" class="table">
            <el-table-column prop="sn" label="SN" width="150" />
            <el-table-column prop="status" label="状态" width="110" />
            <el-table-column prop="certSerial" label="证书" show-overflow-tooltip />
          </el-table>
        </el-card>

        <el-card class="card">
          <template #header>
            <div class="card-title">证书 / mTLS</div>
          </template>
          <div class="cert-box">
            <div>mtlsUrl：mqtts://localhost:8883</div>
            <div>证书序列：{{ form.certSerial || '-' }}</div>
            <div>指纹：{{ form.fingerprintSha256 || '-' }}</div>
          </div>
          <el-button class="mt10" @click="saveCertFiles" :disabled="!certBundle.certPem">保存证书文件</el-button>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="card">
      <template #header>
        <div class="card-title">生产日志</div>
      </template>
      <pre>{{ logs.join('\n') }}</pre>
    </el-card>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue';
import axios from 'axios';
import { ElMessage, ElMessageBox } from 'element-plus';

const active = ref(0);
const ports = ref([]);
const printers = ref([]);
const logs = ref([]);
const batchRows = ref([]);
const certBundle = reactive({ certPem: '', privateKeyPem: '', caCertPem: '' });

const settings = reactive({
  apiBase: 'http://localhost:8080',
  printerName: '',
  silentPrint: false,
  printPreview: false,
  blacklistReason: '工厂工具手动拉黑 / 吊销测试'
});

const form = reactive({
  port: '',
  baudRate: 115200,
  productKey: 'learn-box',
  sn: `SN-${Date.now()}`,
  deviceName: '',
  deviceSecret: '',
  chipId: '',
  mac: '',
  batchNo: 'BATCH-202605',
  model: 'learn-box-v1',
  region: 'CN',
  firmwareVersion: '1.0.0',
  bootstrapUrl: 'http://localhost:8080/api/bootstrap/configs',
  secureElementType: 'SOFTWARE_DEMO',
  certSerial: '',
  fingerprintSha256: ''
});

const batch = reactive({
  count: 100,
  prefix: 'SN-BATCH',
  startNo: 1,
  autoPrint: false
});

const batchProgress = computed(() => {
  if (!batchRows.value.length) return 0;
  const done = batchRows.value.filter((row) => row.status === '完成').length;
  return Math.round((done / batchRows.value.length) * 100);
});

function log(message) {
  logs.value.unshift(`[${new Date().toLocaleTimeString()}] ${message}`);
}

function api(path) {
  return `${settings.apiBase}${path}`;
}

function randomHex(length) {
  const chars = '0123456789abcdef';
  let result = '';
  for (let i = 0; i < length; i += 1) {
    result += chars[Math.floor(Math.random() * chars.length)];
  }
  return result;
}

function generateSn() {
  form.sn = `SN-${Date.now()}`;
  form.deviceName = form.sn;
  log(`已生成 SN：${form.sn}`);
}

function generateSecret() {
  form.deviceSecret = randomHex(32);
  log('已生成一机一密 DeviceSecret');
}

function normalizeForm() {
  if (!form.sn) generateSn();
  if (!form.deviceName) form.deviceName = form.sn;
  if (!form.deviceSecret) generateSecret();
  if (!form.chipId) form.chipId = `CHIP-${Date.now()}`;
  if (!form.mac) form.mac = 'AA:BB:CC:DD:00:01';
}

function buildRegisterPayload(row = form) {
  return {
    sn: row.sn,
    productKey: row.productKey || form.productKey,
    deviceName: row.deviceName || row.sn,
    deviceSecret: row.deviceSecret,
    firmwareVersion: row.firmwareVersion || form.firmwareVersion,
    mac: row.mac || form.mac,
    chipId: row.chipId || form.chipId,
    batchNo: row.batchNo || form.batchNo,
    model: row.model || form.model,
    region: row.region || form.region
  };
}

async function loadPorts() {
  ports.value = await window.factoryApi.listSerial();
  log(`串口列表已刷新，共 ${ports.value.length} 个`);
}

async function loadPrinters() {
  printers.value = await window.factoryApi.listPrinters();
  log(`打印机列表已刷新，共 ${printers.value.length} 个`);
}

async function readHardware() {
  const hw = await window.factoryApi.readHardware({ port: form.port, baudRate: form.baudRate });
  form.chipId = hw.chipId;
  form.mac = hw.mac;
  active.value = 1;
  log(`已读取硬件：chipId=${hw.chipId}, mac=${hw.mac}, source=${hw.source}`);
}

function generateIdentity() {
  normalizeForm();
  active.value = 2;
  log(`已生成身份：SN=${form.sn}, DeviceName=${form.deviceName}`);
}

async function issueCert(row = form) {
  normalizeForm();
  const payload = {
    sn: row.sn,
    chipId: row.chipId,
    secureElementType: row.secureElementType || form.secureElementType,
    validDays: 3650
  };
  const res = await axios.post(api('/api/pki/issue'), payload);
  const data = res.data.data || res.data;
  row.certSerial = data.certSerial;
  row.fingerprintSha256 = data.fingerprintSha256;

  if (row === form) {
    certBundle.certPem = data.certPem || '';
    certBundle.privateKeyPem = data.privateKeyPem || '';
    certBundle.caCertPem = data.caCertPem || '';
    form.certSerial = data.certSerial;
    form.fingerprintSha256 = data.fingerprintSha256;
    active.value = 3;
  }

  log(`证书签发成功：${row.sn} / ${data.certSerial}`);
  return data;
}

async function burn(row = form) {
  normalizeForm();
  const result = await window.factoryApi.burnHardware({ ...row, port: form.port, baudRate: form.baudRate });
  active.value = 4;
  log(`${row.sn} 写入 Flash / 安全芯片完成：${result.message}`);

  // 真实产线流程：烧录成功后必须把同一份身份信息上传到服务端白名单，
  // 否则设备首次激活会报“设备未进入出货白名单”。
  await uploadWhitelist(row);
  return result;
}

function unwrapApiResponse(response, defaultError) {
  const body = response.data;
  if (body && typeof body === 'object' && 'code' in body && body.code !== 0) {
    throw new Error(body.message || defaultError);
  }
  return body && typeof body === 'object' && 'data' in body ? body.data : body;
}

async function uploadWhitelist(row = form) {
  normalizeForm();
  const payload = buildRegisterPayload(row);
  log(`${payload.sn} 开始上传白名单：POST /api/devices/register`);
  const response = await axios.post(api('/api/devices/register'), payload);
  unwrapApiResponse(response, '上传白名单失败');
  active.value = 5;
  log(`${payload.sn} 已上传白名单并写入 device / device_factory`);
  return payload;
}

async function blacklistDevice() {
  normalizeForm();
  const response = await axios.post(api('/api/devices/blacklist'), {
    sn: form.sn,
    reason: settings.blacklistReason || '工厂工具手动拉黑'
  });
  unwrapApiResponse(response, '拉黑失败');
  log(`${form.sn} 已拉黑并写入 device_blacklist`);
  ElMessage.success('设备已拉黑，device_blacklist 已写入');
}

async function unblacklistDevice() {
  normalizeForm();
  const response = await axios.post(api(`/api/devices/unblacklist/${encodeURIComponent(form.sn)}`));
  unwrapApiResponse(response, '解除拉黑失败');
  log(`${form.sn} 已解除黑名单`);
  ElMessage.success('设备已解除黑名单');
}


function buildDeviceJson(row = form) {
  normalizeForm();
  const sn = row.sn || form.sn;
  const deviceName = row.deviceName || sn;
  const config = {
    deviceId: sn,
    sn,
    productKey: row.productKey || form.productKey,
    deviceName,
    deviceSecret: row.deviceSecret || form.deviceSecret,
    chipId: row.chipId || form.chipId,
    mac: row.mac || form.mac,
    firmwareVersion: row.firmwareVersion || form.firmwareVersion,
    batchNo: row.batchNo || form.batchNo,
    model: row.model || form.model,
    region: row.region || form.region,
    apiBase: settings.apiBase,
    bootstrapUrl: `${settings.apiBase}/api/bootstrap/configs`,
    endpoints: {
      bootstrap: '/api/bootstrap/configs',
      activate: '/api/devices/activate',
      shadow: `/api/devices/${sn}/shadow`,
      commandsPending: `/api/commands/pending/${sn}`,
      commandsReport: '/api/commands/report',
      otaCheck: `/api/ota/check/${sn}`,
      otaReport: '/api/ota/report'
    },
    mqtt: {
      host: 'localhost',
      port: 1883,
      useTls: false,
      username: deviceName,
      // Python 模拟器会使用 sha256(deviceSecret) 作为 MQTT password。
      passwordMode: 'sha256(deviceSecret)'
    },
    mtls: {
      host: 'localhost',
      port: 8883,
      useTls: true,
      caCert: `certs/${sn}/ca.crt`,
      clientCert: `certs/${sn}/device.crt`,
      clientKey: `certs/${sn}/device.key`,
      certSerial: row.certSerial || form.certSerial || '',
      fingerprintSha256: row.fingerprintSha256 || form.fingerprintSha256 || ''
    },
    provisioning: {
      // BLE 配网模拟：true 表示设备启动后先等待 App 写入 Wi-Fi，再访问服务器。
      waitBleProvision: true,
      provisionFile: `provision/${sn}.json`
    },
    generatedAt: new Date().toISOString()
  };
  return JSON.stringify(config, null, 2);
}

async function downloadDeviceJson(row = form) {
  try {
    normalizeForm();
    const sn = row.sn || form.sn;
    const result = await window.factoryApi.saveTextFile({
      title: '下载设备模拟器配置',
      defaultPath: `device-${sn}.json`,
      filters: [{ name: 'JSON', extensions: ['json'] }],
      content: buildDeviceJson(row)
    });
    log(result.ok ? `设备配置已导出：${result.path}` : result.message);
    if (result.ok) {
      ElMessage.success(`已导出 device-${sn}.json`);
    }
  } catch (error) {
    log(`导出设备配置失败：${error.message}`);
    ElMessage.error(error.message || '导出设备配置失败');
  }
}

async function printLabel(row = form) {
  normalizeForm();
  const result = await window.factoryApi.printLabel({
    sn: row.sn,
    qr: row.sn,
    productKey: row.productKey || form.productKey,
    model: row.model || form.model,
    batchNo: row.batchNo || form.batchNo,
    printerName: settings.printerName,
    silent: settings.silentPrint,
    preview: settings.printPreview
  });
  active.value = 6;
  log(`${row.sn} 标签打印：${result.message}`);
  return result;
}

async function oneClickSingle() {
  try {
    await readHardware();
    generateIdentity();
    await issueCert();
    await burn();
    await printLabel();
    ElMessage.success('单台设备生产流程完成');
  } catch (error) {
    log(`单台流程失败：${error.message}`);
    ElMessage.error(error.message || '单台流程失败');
  }
}

function createBatchRow(index) {
  const no = String(batch.startNo + index).padStart(6, '0');
  return {
    sn: `${batch.prefix}-${no}`,
    productKey: form.productKey,
    deviceName: `${batch.prefix}-${no}`,
    deviceSecret: randomHex(32),
    chipId: `CHIP-${batch.prefix}-${no}`,
    mac: `AA:BB:${randomHex(2).toUpperCase()}:${randomHex(2).toUpperCase()}:${randomHex(2).toUpperCase()}:${randomHex(2).toUpperCase()}`,
    batchNo: form.batchNo,
    model: form.model,
    region: form.region,
    firmwareVersion: form.firmwareVersion,
    secureElementType: form.secureElementType,
    status: '待生产',
    certSerial: ''
  };
}

async function runBatch() {
  try {
    await ElMessageBox.confirm(`确认一键生产 ${batch.count} 台设备？`, '批量生产确认', { type: 'warning' });
  } catch (_) {
    return;
  }

  batchRows.value = Array.from({ length: batch.count }, (_, index) => createBatchRow(index));
  for (const row of batchRows.value) {
    try {
      row.status = '上传白名单';
      await uploadWhitelist(row);
      row.status = '签发证书';
      const cert = await issueCert(row);
      row.certSerial = cert.certSerial;
      row.status = '烧录';
      await burn(row);
      if (batch.autoPrint) {
        row.status = '打印标签';
        await printLabel(row);
      }
      row.status = '完成';
    } catch (error) {
      row.status = '失败';
      log(`${row.sn} 批量生产失败：${error.message}`);
    }
  }
  ElMessage.success('批量生产任务结束');
}

async function exportBatchCsv() {
  const header = 'SN,ProductKey,DeviceName,DeviceSecret,ChipId,MAC,BatchNo,Model,Region,CertSerial,Status';
  const body = batchRows.value
    .map((row) => [
      row.sn,
      row.productKey,
      row.deviceName,
      row.deviceSecret,
      row.chipId,
      row.mac,
      row.batchNo,
      row.model,
      row.region,
      row.certSerial,
      row.status
    ].join(','))
    .join('\n');
  const content = `${header}\n${body}`;
  const result = await window.factoryApi.saveTextFile({
    title: '导出批次 CSV',
    defaultPath: `${form.batchNo || 'batch'}-devices.csv`,
    filters: [{ name: 'CSV', extensions: ['csv'] }],
    content
  });
  log(result.ok ? `CSV 已导出：${result.path}` : result.message);
}

async function saveCertFiles() {
  if (!certBundle.certPem) return;
  const content = [
    '===== device.crt =====',
    certBundle.certPem,
    '===== device.key =====',
    certBundle.privateKeyPem,
    '===== ca.crt =====',
    certBundle.caCertPem
  ].join('\n');
  const result = await window.factoryApi.saveTextFile({
    title: '保存设备证书',
    defaultPath: `${form.sn}-mtls-certs.txt`,
    filters: [{ name: 'Text', extensions: ['txt'] }],
    content
  });
  log(result.ok ? `证书已保存：${result.path}` : result.message);
}

loadPorts();
loadPrinters();
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 24px;
  background: #f5f7fb;
  color: #1f2937;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.header h1 {
  margin: 0;
  font-size: 26px;
}

.header p {
  margin: 6px 0 0;
  color: #6b7280;
}

.layout {
  margin-top: 18px;
}

.card {
  margin-top: 18px;
  border-radius: 16px;
}

.card-title {
  font-weight: 700;
}

.inline-row {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}

.inline-row.full {
  width: 100%;
}

.inline-row.full > * {
  flex: 1;
}

.w260 {
  width: 260px;
}

.w360 {
  width: 360px;
}

.actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 14px;
}

.actions.compact {
  margin-top: 6px;
}

.progress {
  margin: 16px 0;
}

.table {
  margin-top: 10px;
}

.cert-box {
  line-height: 1.8;
  color: #374151;
  word-break: break-all;
}

.mt10 {
  margin-top: 10px;
}

pre {
  min-height: 170px;
  max-height: 300px;
  overflow: auto;
  padding: 16px;
  background: #111827;
  color: #d1fae5;
  border-radius: 12px;
  white-space: pre-wrap;
}
</style>
