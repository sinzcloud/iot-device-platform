<template>
  <div>
    <el-card>
      <template #header>OTA 固件包</template>
      <el-form :inline="true" :model="pkg" label-width="100px">
        <el-form-item label="ProductKey"><el-input v-model="pkg.productKey" /></el-form-item>
        <el-form-item label="版本"><el-input v-model="pkg.version" /></el-form-item>
        <el-form-item label="型号"><el-input v-model="pkg.model" /></el-form-item>
        <el-form-item label="下载URL"><el-input v-model="pkg.url" style="width: 360px" /></el-form-item>
        <el-form-item label="SHA256"><el-input v-model="pkg.sha256" /></el-form-item>
        <el-form-item label="签名"><el-input v-model="pkg.signature" /></el-form-item>
        <el-form-item label="回滚版本"><el-input v-model="pkg.rollbackVersion" /></el-form-item>
        <el-form-item><el-button type="primary" @click="createPackage">创建固件包</el-button></el-form-item>
      </el-form>
    </el-card>

    <el-card class="mt">
      <template #header>灰度策略</template>
      <el-form :inline="true" :model="campaign" label-width="100px">
        <el-form-item label="固件包ID"><el-input-number v-model="campaign.packageId" /></el-form-item>
        <el-form-item label="灰度百分比"><el-input-number v-model="campaign.percentage" :min="1" :max="100" /></el-form-item>
        <el-form-item label="批次"><el-input v-model="campaign.batchNos" /></el-form-item>
        <el-form-item label="地区"><el-input v-model="campaign.regions" /></el-form-item>
        <el-form-item label="型号"><el-input v-model="campaign.models" /></el-form-item>
        <el-form-item><el-button type="success" @click="createCampaign">创建灰度活动</el-button></el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="16" class="mt">
      <el-col :span="12">
        <el-card>
          <template #header>固件包列表</template>
          <el-table :data="packages" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="version" label="版本" width="100" />
            <el-table-column prop="status" label="状态" width="120" />
            <el-table-column prop="signatureAlg" label="签名算法" width="120" />
            <el-table-column prop="rollbackVersion" label="回滚版本" width="120" />
            <el-table-column label="操作" width="180">
              <template #default="scope">
                <el-button size="small" type="primary" @click="publish(scope.row.id)">发布</el-button>
                <el-button size="small" type="danger" @click="rollback(scope.row.id)">回滚</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>OTA 统计</template>
          <pre>{{ JSON.stringify(stats, null, 2) }}</pre>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt">
      <template #header>升级任务</template>
      <el-table :data="tasks" border stripe>
        <el-table-column prop="id" label="任务ID" width="90" />
        <el-table-column prop="sn" label="SN" width="120" />
        <el-table-column prop="packageId" label="包ID" width="90" />
        <el-table-column prop="status" label="状态" width="130" />
        <el-table-column prop="progress" label="进度" width="160">
          <template #default="scope"><el-progress :percentage="scope.row.progress || 0" /></template>
        </el-table-column>
        <el-table-column prop="message" label="消息" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const packages = ref([])
const tasks = ref([])
const stats = ref({})

const pkg = reactive({
  productKey: 'learn-box',
  version: '1.1.0',
  url: 'https://example.com/fw/learn-box-1.1.0.bin',
  sha256: 'demo-sha256',
  signature: 'demo-rsa-signature',
  signatureAlg: 'RSA-SHA256',
  model: 'LB-A1',
  minVersion: '1.0.0',
  rollbackVersion: '1.0.0',
  sizeBytes: 1024,
  changelog: '修复心跳稳定性，增强 OTA 回滚能力',
  forceUpgrade: false
})

const campaign = reactive({
  packageId: 1,
  productKey: 'learn-box',
  name: '首批灰度',
  strategy: 'HASH_PERCENT',
  percentage: 30,
  batchNos: 'BATCH-202605',
  regions: 'CN',
  models: 'LB-A1'
})

async function load() {
  packages.value = await http.get('/ota/packages')
  tasks.value = await http.get('/ota/tasks')
  stats.value = await http.get('/ota/stats')
}

async function createPackage() {
  const created = await http.post('/ota/packages', pkg)
  campaign.packageId = created.id
  ElMessage.success(`固件包创建成功，ID=${created.id}`)
  await load()
}

async function createCampaign() {
  await http.post('/ota/campaigns', campaign)
  ElMessage.success('灰度活动创建成功')
  await load()
}

async function publish(id) {
  await http.post(`/ota/publish/${id}`)
  ElMessage.success('固件包已发布')
  await load()
}

async function rollback(id) {
  await http.post(`/ota/rollback/${id}`)
  ElMessage.success('固件包已回滚')
  await load()
}

onMounted(load)
</script>

<style scoped>
.mt {
  margin-top: 18px;
}

pre {
  margin: 0;
  white-space: pre-wrap;
}
</style>
