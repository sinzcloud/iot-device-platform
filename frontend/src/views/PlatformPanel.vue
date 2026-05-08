<template>
  <div class="page">
    <el-card shadow="never">
      <template #header>Bootstrap 动态地址配置</template>
      <el-form :model="bootstrap" label-width="130px">
        <el-row :gutter="16">
          <el-col :span="6"><el-form-item label="产品"><el-input v-model="bootstrap.productKey" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="环境"><el-input v-model="bootstrap.env" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="版本"><el-input-number v-model="bootstrap.configVersion" /></el-form-item></el-col>
          <el-col :span="6"><el-form-item label="启用"><el-switch v-model="bootstrap.enabled" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="MQTT TCP"><el-input v-model="bootstrap.mqttTcpUrl" /></el-form-item>
        <el-form-item label="MQTT WS"><el-input v-model="bootstrap.mqttWsUrl" /></el-form-item>
        <el-form-item label="API地址"><el-input v-model="bootstrap.apiBaseUrl" /></el-form-item>
        <el-form-item label="OTA地址"><el-input v-model="bootstrap.otaBaseUrl" /></el-form-item>
        <el-button type="primary" @click="saveBootstrap">保存配置</el-button>
        <el-button @click="loadBootstrap">刷新列表</el-button>
      </el-form>
      <el-table :data="bootstrapRows" class="mt" border>
        <el-table-column prop="product_key" label="产品" />
        <el-table-column prop="env" label="环境" />
        <el-table-column prop="mqtt_ws_url" label="MQTT WS" />
        <el-table-column prop="api_base_url" label="API" />
        <el-table-column prop="config_version" label="版本" width="80" />
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header>设备命令下发</template>
      <el-form :model="cmd" inline>
        <el-form-item label="设备SN"><el-input v-model="cmd.sn" /></el-form-item>
        <el-form-item label="命令类型"><el-input v-model="cmd.commandType" /></el-form-item>
        <el-form-item label="参数"><el-input v-model="cmd.payload" /></el-form-item>
        <el-button type="primary" @click="createCommand">下发命令</el-button>
        <el-button @click="loadCommands">刷新</el-button>
      </el-form>
      <el-table :data="commandRows" class="mt" border>
        <el-table-column prop="command_id" label="命令ID" width="220" />
        <el-table-column prop="sn" label="设备SN" />
        <el-table-column prop="command_type" label="类型" />
        <el-table-column prop="status" label="状态" />
        <el-table-column prop="result_message" label="结果" />
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header>用户 / 设备绑定 / 订单 / 订阅</template>
      <el-space wrap>
        <el-input v-model="user.username" placeholder="用户名" />
        <el-input v-model="user.nickname" placeholder="昵称" />
        <el-button type="primary" @click="createUser">创建用户</el-button>
        <el-input v-model="bind.sn" placeholder="设备SN" />
        <el-input-number v-model="bind.userId" placeholder="用户ID" />
        <el-button type="success" @click="bindDevice">绑定设备</el-button>
        <el-input-number v-model="order.userId" placeholder="用户ID" />
        <el-input-number v-model="order.amountCent" placeholder="金额分" />
        <el-button @click="createOrder">创建订单</el-button>
        <el-button @click="subscribe">开通月费</el-button>
        <el-button @click="loadBusiness">刷新业务数据</el-button>
      </el-space>

      <el-tabs class="mt">
        <el-tab-pane label="用户"><el-table :data="users" border><el-table-column prop="id" label="ID" width="80" /><el-table-column prop="username" label="用户名" /><el-table-column prop="nickname" label="昵称" /><el-table-column prop="role" label="角色" /></el-table></el-tab-pane>
        <el-tab-pane label="绑定"><el-table :data="binds" border><el-table-column prop="sn" label="SN" /><el-table-column prop="user_id" label="用户ID" /><el-table-column prop="bind_role" label="角色" /><el-table-column prop="status" label="状态" /></el-table></el-tab-pane>
        <el-tab-pane label="订单"><el-table :data="orders" border><el-table-column prop="order_no" label="订单号" /><el-table-column prop="user_id" label="用户ID" /><el-table-column prop="amount_cent" label="金额分" /><el-table-column prop="status" label="状态" /></el-table></el-tab-pane>
        <el-tab-pane label="订阅"><el-table :data="subscriptions" border><el-table-column prop="user_id" label="用户ID" /><el-table-column prop="sn" label="SN" /><el-table-column prop="plan_code" label="套餐" /><el-table-column prop="status" label="状态" /></el-table></el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const bootstrap = reactive({
  productKey: 'learn-box',
  env: 'prod',
  mqttTcpUrl: 'tcp://localhost:1883',
  mqttWsUrl: 'ws://localhost:8083/mqtt',
  apiBaseUrl: 'http://localhost:8080/api',
  otaBaseUrl: 'http://localhost:8080/api/ota',
  configVersion: 1,
  enabled: true,
  remark: '本地演示'
})
const bootstrapRows = ref([])
const cmd = reactive({ sn: 'SN100001', commandType: 'sync_config', payload: '{"volume":60}' })
const commandRows = ref([])
const user = reactive({ username: 'parent001', nickname: '家长001', phone: '13800000001', role: 'PARENT' })
const bind = reactive({ sn: 'SN100001', userId: 1, bindRole: 'OWNER' })
const order = reactive({ userId: 1, orderType: 'SUBSCRIPTION', amountCent: 1990, relatedSn: 'SN100001' })
const users = ref([])
const binds = ref([])
const orders = ref([])
const subscriptions = ref([])

async function saveBootstrap() {
  await http.post('/bootstrap/configs', bootstrap)
  ElMessage.success('Bootstrap 配置已保存')
  await loadBootstrap()
}

async function loadBootstrap() {
  const res = await http.get('/bootstrap/configs')
  bootstrapRows.value = res.data.data
}

async function createCommand() {
  await http.post('/commands', { ...cmd, qos: 1, expireSeconds: 300 })
  ElMessage.success('命令已创建')
  await loadCommands()
}

async function loadCommands() {
  const res = await http.get('/commands')
  commandRows.value = res.data.data
}

async function createUser() {
  await http.post('/business/users', user)
  ElMessage.success('用户已创建')
  await loadBusiness()
}

async function bindDevice() {
  await http.post('/business/device-binds', bind)
  ElMessage.success('设备已绑定')
  await loadBusiness()
}

async function createOrder() {
  await http.post('/business/orders', order)
  ElMessage.success('订单已创建')
  await loadBusiness()
}

async function subscribe() {
  await http.post('/business/subscriptions', { userId: order.userId, sn: order.relatedSn, planCode: 'MONTHLY_VIP' })
  ElMessage.success('订阅已开通')
  await loadBusiness()
}

async function loadBusiness() {
  users.value = (await http.get('/business/users')).data.data
  binds.value = (await http.get('/business/device-binds')).data.data
  orders.value = (await http.get('/business/orders')).data.data
  subscriptions.value = (await http.get('/business/subscriptions')).data.data
}

onMounted(() => {
  loadBootstrap()
  loadCommands()
  loadBusiness()
})
</script>

<style scoped>
.page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.mt {
  margin-top: 16px;
}
</style>
