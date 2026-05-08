<template>
  <el-card>
    <template #header>设备影子</template>
    <el-form label-width="120px" :model="form">
      <el-form-item label="设备 SN">
        <el-input v-model="form.sn" style="width: 300px" />
      </el-form-item>
      <el-form-item label="期望状态 desired">
        <el-input v-model="form.desiredJson" type="textarea" :rows="5" />
      </el-form-item>
      <el-form-item label="上报状态 reported">
        <el-input v-model="form.reportedJson" type="textarea" :rows="5" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="save">更新设备影子</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup>
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const form = reactive({
  sn: 'SN100001',
  desiredJson: '{"volume": 60, "screenBrightness": 80}',
  reportedJson: '{"battery": 88, "wifi": "good"}'
})

async function save() {
  await http.post(`/devices/${form.sn}/shadow`, {
    desiredJson: form.desiredJson,
    reportedJson: form.reportedJson
  })
  ElMessage.success('设备影子更新成功')
}
</script>
