<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>
        <div class="card-title">网页版硬件模拟器（mqtt.js + EMQX WebSocket）</div>
      </template>

      <el-alert
        title="模拟真实设备：先通过 Bootstrap 获取 MQTT 地址，再连接 EMQX WebSocket，随后发布上线、心跳、影子、OTA 状态，并订阅云端命令 Topic。"
        type="info"
        show-icon
        :closable="false"
      />

      <el-form :model="device" label-width="130px" class="form">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="产品标识">
              <el-input v-model="device.productKey" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="设备SN">
              <el-input v-model="device.sn" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="DeviceSecret">
              <el-input v-model="device.secret" show-password />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="固件版本">
              <el-input v-model="device.version" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="MQTT WS地址">
              <el-input v-model="mqttUrl" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="连接状态">
              <el-tag :type="connected ? 'success' : 'info'">{{ connected ? '已连接' : '未连接' }}</el-tag>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item>
          <el-button type="primary" @click="loadBootstrap">1. 获取 Bootstrap 配置</el-button>
          <el-button type="success" @click="connectMqtt">2. 连接 MQTT</el-button>
          <el-button @click="publishHeartbeat">发送心跳</el-button>
          <el-button @click="reportShadow">上报影子</el-button>
          <el-button @click="checkOta">检查 OTA</el-button>
          <el-button type="danger" @click="disconnectMqtt">断开</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="16" class="mt">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header>云端命令</template>
          <el-form :model="command" label-width="100px">
            <el-form-item label="命令类型">
              <el-input v-model="command.commandType" />
            </el-form-item>
            <el-form-item label="命令参数">
              <el-input v-model="command.payload" type="textarea" :rows="4" />
            </el-form-item>
            <el-button type="primary" @click="createCommand">创建命令</el-button>
            <el-button @click="pollCommands">设备轮询命令</el-button>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never">
          <template #header>OTA 验签模拟</template>
          <el-form :model="firmware" label-width="100px">
            <el-form-item label="固件内容">
              <el-input v-model="firmware.text" type="textarea" :rows="4" />
            </el-form-item>
            <el-button @click="signFirmware">生成 SHA256 + 签名</el-button>
            <el-button type="success" @click="verifyFirmware">验签</el-button>
          </el-form>
          <pre class="json">{{ firmwareResult }}</pre>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt" shadow="never">
      <template #header>模拟器日志</template>
      <pre class="log">{{ logs.join('\n') }}</pre>
    </el-card>
  </div>
</template>

<script setup>
import { onBeforeUnmount, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import mqtt from 'mqtt'
import http from '../api/http'

const device = reactive({
  productKey: 'learn-box',
  sn: 'SN100001',
  secret: 'demo-secret-001',
  version: '1.0.0'
})

const command = reactive({
  commandType: 'sync_config',
  payload: '{"volume":60,"language":"zh-CN"}'
})

const firmware = reactive({
  text: 'demo firmware binary content v2'
})

const firmwareResult = ref('')
const mqttUrl = ref('ws://localhost:8083/mqtt')
const connected = ref(false)
const logs = ref([])
let client = null
let heartbeatTimer = null

function log(message) {
  logs.value.unshift(`[${new Date().toLocaleTimeString()}] ${message}`)
  logs.value = logs.value.slice(0, 120)
}

async function loadBootstrap() {
  const res = await http.get('/bootstrap/resolve', {
    params: {
      productKey: device.productKey,
      env: 'prod'
    }
  })
  mqttUrl.value = res.data.data.mqtt_ws_url || res.data.data.mqttWsUrl || mqttUrl.value
  log(`Bootstrap 配置获取成功：${mqttUrl.value}`)
}

function connectMqtt() {
  if (client) {
    client.end(true)
  }
  client = mqtt.connect(mqttUrl.value, {
    clientId: `web-simulator-${device.sn}-${Date.now()}`,
    username: device.sn,
    password: device.secret,
    clean: true,
    reconnectPeriod: 3000
  })

  client.on('connect', () => {
    connected.value = true
    log('MQTT 已连接')
    client.subscribe(`cloud/${device.sn}/command`, { qos: 1 })
    client.publish(`device/${device.sn}/event/online`, JSON.stringify({ sn: device.sn, status: 'ONLINE' }), { qos: 1 })
    heartbeatTimer = window.setInterval(publishHeartbeat, 15000)
  })

  client.on('message', async (topic, payload) => {
    log(`收到云端 Topic=${topic} Payload=${payload.toString()}`)
  })

  client.on('close', () => {
    connected.value = false
    log('MQTT 连接关闭')
  })

  client.on('error', error => {
    log(`MQTT 错误：${error.message}`)
  })
}

function disconnectMqtt() {
  if (heartbeatTimer) {
    window.clearInterval(heartbeatTimer)
  }
  if (client) {
    client.end(true)
    client = null
  }
  connected.value = false
}

function publishHeartbeat() {
  const payload = {
    sn: device.sn,
    firmwareVersion: device.version,
    timestamp: Date.now()
  }
  if (client?.connected) {
    client.publish(`device/${device.sn}/heartbeat`, JSON.stringify(payload), { qos: 1 })
  }
  http.post('/devices/heartbeat', payload).catch(() => {})
  log(`心跳上报：${JSON.stringify(payload)}`)
}

async function reportShadow() {
  const payload = {
    sn: device.sn,
    reportedJson: JSON.stringify({ battery: 88, online: true, version: device.version })
  }
  await http.post('/devices/shadow', payload)
  if (client?.connected) {
    client.publish(`device/${device.sn}/shadow/reported`, payload.reportedJson, { qos: 1 })
  }
  log(`影子上报：${payload.reportedJson}`)
}

async function checkOta() {
  const res = await http.get(`/ota/check/${device.sn}`)
  const task = res.data.data
  if (!task) {
    log('OTA 检查：暂无升级任务')
    return
  }
  log(`OTA 命中任务：${JSON.stringify(task)}`)
  await http.post('/ota/report', { taskId: task.taskId, status: 'DOWNLOADING', progress: 30, message: '模拟下载中' })
  await http.post('/ota/report', { taskId: task.taskId, status: 'VERIFYING', progress: 60, message: '模拟校验SHA256和签名' })
  await http.post('/ota/report', { taskId: task.taskId, status: 'INSTALLING', progress: 90, message: '模拟安装中' })
  await http.post('/ota/report', { taskId: task.taskId, status: 'SUCCESS', progress: 100, message: '模拟升级成功' })
  device.version = task.version
  log(`OTA 完成，当前版本：${device.version}`)
}

async function createCommand() {
  const res = await http.post('/commands', {
    sn: device.sn,
    commandType: command.commandType,
    payload: command.payload,
    qos: 1,
    expireSeconds: 300
  })
  const created = res.data.data
  log(`命令已创建：${created.command_id || created.commandId}`)
  if (client?.connected) {
    client.publish(`cloud/${device.sn}/command`, JSON.stringify(created), { qos: 1 })
  }
}

async function pollCommands() {
  const res = await http.get(`/commands/pending/${device.sn}`)
  for (const item of res.data.data) {
    const commandId = item.command_id || item.commandId
    await http.post('/commands/report', { commandId, status: 'ACKED', resultMessage: '网页版模拟器已收到命令' })
    await http.post('/commands/report', { commandId, status: 'SUCCESS', resultMessage: '网页版模拟器执行成功' })
    log(`命令执行完成：${commandId}`)
  }
  ElMessage.success('命令轮询完成')
}

async function signFirmware() {
  const res = await http.post('/ota/firmware/sign', { firmwareText: firmware.text })
  firmwareResult.value = JSON.stringify(res.data.data, null, 2)
}

async function verifyFirmware() {
  const parsed = JSON.parse(firmwareResult.value || '{}')
  const res = await http.post('/ota/firmware/verify', {
    firmwareText: firmware.text,
    sha256: parsed.sha256,
    signature: parsed.signature
  })
  firmwareResult.value = JSON.stringify(res.data.data, null, 2)
}

onBeforeUnmount(disconnectMqtt)
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.form {
  margin-top: 16px;
}

.mt {
  margin-top: 16px;
}

.card-title {
  font-weight: 700;
}

.log,
.json {
  min-height: 180px;
  padding: 12px;
  overflow: auto;
  background: #101828;
  color: #d0d5dd;
  border-radius: 8px;
}
</style>
