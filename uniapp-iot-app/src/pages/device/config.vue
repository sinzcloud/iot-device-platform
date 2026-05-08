<template>
  <view class="container">
    <view class="card">
      <view class="title">蓝牙配网模拟</view>
      <view class="desc">
        真实场景中，设备未联网，不能请求服务器。这里用本机 BLE 模拟通道代替真实蓝牙：App 把 Wi-Fi 信息写入本机 Python 设备模拟器，设备收到后才开始 Bootstrap、激活、MQTT 上线。
      </view>
      <input class="input" v-model="sn" placeholder="设备 SN，例如 SN-WEB-0001" />
      <input class="input" v-model="ssid" placeholder="Wi-Fi 名称" />
      <input class="input" v-model="wifiPassword" placeholder="Wi-Fi 密码" password />
      <input class="input" v-model="bleUrl" placeholder="BLE 模拟地址，例如 http://127.0.0.1:19090/ble/provision" />
      <button class="btn" type="primary" @click="sendBleProvision">通过 BLE 写入 Wi-Fi</button>
      <button class="btn" @click="checkBleStatus">检查 BLE 设备状态</button>
    </view>

    <view class="card">
      <view class="sub-title">操作步骤</view>
      <view class="desc">1. 先启动设备：scripts\run-python-device-ble.cmd {{ sn }}</view>
      <view class="desc">2. 设备日志会显示“等待 App 通过 BLE 写入 Wi-Fi 配置”</view>
      <view class="desc">3. 在本页面点击“通过 BLE 写入 Wi-Fi”</view>
      <view class="desc">4. 设备收到 Wi-Fi 后才会访问后端并连接 MQTT</view>
    </view>

    <view class="card">
      <view class="sub-title">配网日志</view>
      <view class="code">{{ logText }}</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const pages = getCurrentPages();
const current = pages[pages.length - 1];
const sn = ref(current?.options?.sn || 'SN-WEB-0001');
const ssid = ref('Home-WiFi');
const wifiPassword = ref('12345678');
const bleUrl = ref('http://127.0.0.1:19090/ble/provision');
const logText = ref('等待操作');

function appendLog(message) {
  const now = new Date().toLocaleTimeString();
  logText.value = `[${now}] ${message}\n` + logText.value;
}

function sendBleProvision() {
  appendLog(`准备通过 BLE 模拟通道写入 Wi-Fi 到设备 ${sn.value}`);
  uni.request({
    url: bleUrl.value,
    method: 'POST',
    data: {
      deviceId: sn.value,
      ssid: ssid.value,
      password: wifiPassword.value,
      provisionMode: 'BLE_SIMULATED'
    },
    header: {
      'Content-Type': 'application/json'
    },
    success: (res) => {
      const body = res.data || {};
      appendLog(`BLE 写入响应：HTTP ${res.statusCode} ${JSON.stringify(body)}`);
      if (body.code === 0) {
        const devices = uni.getStorageSync('devices') || [];
        const exists = devices.some((d) => d.sn === sn.value);
        if (!exists) {
          devices.push({ sn: sn.value, name: '学习机设备', version: '1.0.0', status: 'PROVISIONING' });
          uni.setStorageSync('devices', devices);
        }
        uni.showToast({ title: 'BLE配网已发送', icon: 'success' });
        setTimeout(() => uni.reLaunch({ url: '/pages/device/list' }), 900);
      } else {
        uni.showToast({ title: body.message || 'BLE配网失败', icon: 'none' });
      }
    },
    fail: (err) => {
      appendLog(`BLE 写入失败：${err.errMsg}`);
      uni.showToast({ title: '请先启动设备BLE模拟器', icon: 'none' });
    }
  });
}

function checkBleStatus() {
  const statusUrl = bleUrl.value.replace('/ble/provision', '/ble/status');
  uni.request({
    url: statusUrl,
    method: 'GET',
    success: (res) => appendLog(`BLE 状态：HTTP ${res.statusCode} ${JSON.stringify(res.data)}`),
    fail: (err) => appendLog(`BLE 状态检查失败：${err.errMsg}`)
  });
}
</script>
