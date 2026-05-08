<template>
  <div>
    <el-card>
      <template #header>PCBA 烧录 / 白名单 / 黑名单</template>
      <el-form :inline="true" :model="form" label-width="100px">
        <el-form-item label="ProductKey">
          <el-input v-model="form.productKey" />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="form.batchNo" />
        </el-form-item>
        <el-form-item label="SN">
          <el-input v-model="form.sn" />
        </el-form-item>
        <el-form-item label="MAC">
          <el-input v-model="form.mac" />
        </el-form-item>
        <el-form-item label="ChipId">
          <el-input v-model="form.chipId" />
        </el-form-item>
        <el-form-item label="型号">
          <el-input v-model="form.model" />
        </el-form-item>
        <el-form-item label="地区">
          <el-input v-model="form.region" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="burn">PCBA 烧录</el-button>
          <el-button @click="load">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="mt">
      <template #header>设备列表</template>
      <el-table :data="devices" border stripe>
        <el-table-column prop="sn" label="SN" width="120" />
        <el-table-column prop="productKey" label="ProductKey" width="120" />
        <el-table-column prop="deviceSecret" label="DeviceSecret" width="220" />
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column prop="firmwareVersion" label="固件" width="100" />
        <el-table-column prop="batchNo" label="批次" width="130" />
        <el-table-column prop="model" label="型号" width="100" />
        <el-table-column prop="region" label="地区" width="90" />
        <el-table-column prop="lastHeartbeatAt" label="最近心跳" min-width="170" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="scope">
            <el-button size="small" type="danger" @click="blacklist(scope.row.sn)">拉黑</el-button>
            <el-button size="small" @click="unblacklist(scope.row.sn)">解除</el-button>
            <el-button size="small" type="primary" @click="showAudit(scope.row.sn)">日志</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="auditVisible" title="设备审计日志" width="900px">
      <el-table :data="auditLogs" border>
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column prop="action" label="动作" width="160" />
        <el-table-column prop="result" label="结果" width="100" />
        <el-table-column prop="detail" label="详情" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const devices = ref([])
const auditVisible = ref(false)
const auditLogs = ref([])

const form = reactive({
  productKey: 'learn-box',
  batchNo: 'BATCH-202605',
  sn: 'SN100010',
  mac: '00:11:22:33:44:10',
  chipId: 'CHIP100010',
  model: 'LB-A1',
  region: 'CN'
})

async function load() {
  devices.value = await http.get('/devices')
}

async function burn() {
  await http.post('/devices/pcba/burn', form)
  ElMessage.success('PCBA 烧录成功，设备已进入出货白名单')
  await load()
}

async function blacklist(sn) {
  await http.post('/devices/blacklist', { sn, reason: '后台手动拉黑测试' })
  ElMessage.success('设备已拉黑并吊销 Token')
  await load()
}

async function unblacklist(sn) {
  await http.post(`/devices/unblacklist/${sn}`)
  ElMessage.success('设备已解除黑名单')
  await load()
}

async function showAudit(sn) {
  auditLogs.value = await http.get(`/devices/${sn}/audit`)
  auditVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.mt {
  margin-top: 18px;
}
</style>
