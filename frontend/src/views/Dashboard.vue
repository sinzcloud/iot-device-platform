<template>
  <div>
    <el-row :gutter="16">
      <el-col v-for="item in cards" :key="item.key" :span="4">
        <el-card shadow="hover">
          <div class="card-title">{{ item.label }}</div>
          <div class="card-value">{{ data[item.key] ?? 0 }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt">
      <template #header>平台说明</template>
      <el-timeline>
        <el-timeline-item>PCBA 烧录：生成 SN、ChipId、DeviceSecret，并进入出货白名单。</el-timeline-item>
        <el-timeline-item>首次激活：设备使用签名证明自己不是伪造设备。</el-timeline-item>
        <el-timeline-item>设备保活：心跳写入 Redis TTL，定时任务自动判断离线。</el-timeline-item>
        <el-timeline-item>OTA 灰度：按批次、地区、型号和 Hash 百分比生成升级任务。</el-timeline-item>
        <el-timeline-item>OTA 状态机：PENDING → DOWNLOADING → VERIFYING → INSTALLING → SUCCESS / FAILED。</el-timeline-item>
      </el-timeline>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '../api/http'

const data = ref({})
const cards = computed(() => [
  { key: 'total', label: '设备总数' },
  { key: 'online', label: '在线' },
  { key: 'offline', label: '离线' },
  { key: 'whitelisted', label: '白名单' },
  { key: 'activated', label: '已激活' },
  { key: 'blacklisted', label: '黑名单' }
])

async function load() {
  data.value = await http.get('/devices/dashboard')
}

onMounted(load)
</script>

<style scoped>
.card-title {
  color: #667085;
  font-size: 13px;
}

.card-value {
  margin-top: 10px;
  font-size: 30px;
  font-weight: 700;
}

.mt {
  margin-top: 18px;
}
</style>
