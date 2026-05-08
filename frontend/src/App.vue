<template>
  <el-container class="layout">
    <el-aside width="230px" class="aside">
      <div class="logo">IoT Device Platform</div>
      <el-menu :default-active="active" class="menu" @select="active = $event">
        <el-menu-item index="dashboard">控制台</el-menu-item>
        <el-menu-item index="device">设备与 PCBA</el-menu-item>
        <el-menu-item index="ota">OTA 升级</el-menu-item>
        <el-menu-item index="shadow">设备影子</el-menu-item>
        <el-menu-item index="simulator">网页版硬件模拟器</el-menu-item>
        <el-menu-item index="platform">命令/业务/Bootstrap</el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div>
          <strong>智能硬件后端演示平台</strong>
          <span class="sub-title">PCBA 身份认证 / 一机一密 / OTA 灰度 / 设备保活</span>
        </div>
        <el-button type="primary" @click="seed">初始化演示数据</el-button>
      </el-header>

      <el-main class="main">
        <Dashboard v-if="active === 'dashboard'" />
        <DevicePanel v-if="active === 'device'" />
        <OtaPanel v-if="active === 'ota'" />
        <ShadowPanel v-if="active === 'shadow'" />
        <SimulatorPanel v-if="active === 'simulator'" />
        <PlatformPanel v-if="active === 'platform'" />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from './api/http'
import Dashboard from './views/Dashboard.vue'
import DevicePanel from './views/DevicePanel.vue'
import OtaPanel from './views/OtaPanel.vue'
import ShadowPanel from './views/ShadowPanel.vue'
import SimulatorPanel from './views/SimulatorPanel.vue'
import PlatformPanel from './views/PlatformPanel.vue'

const active = ref('dashboard')

async function seed() {
  await http.post('/mock/seed')
  ElMessage.success('演示数据初始化完成')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  background: #f5f7fb;
}

.aside {
  background: #101828;
  color: #fff;
}

.logo {
  height: 60px;
  line-height: 60px;
  padding-left: 20px;
  font-size: 18px;
  font-weight: 700;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.menu {
  border-right: none;
}

.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
}

.sub-title {
  margin-left: 14px;
  color: #667085;
  font-size: 13px;
}

.main {
  padding: 20px;
}
</style>
