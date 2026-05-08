<template>
  <view class="container">
    <view class="card">
      <view class="row">
        <view>
          <view class="title">设备详情</view>
          <view class="desc">SN：{{ sn }}</view>
          <view class="desc">固件版本：1.0.0</view>
        </view>
        <view class="badge">ONLINE</view>
      </view>
    </view>

    <view class="card">
      <button class="btn" type="primary" @click="goControl">设备控制</button>
      <button class="btn" @click="goShadow">查看影子</button>
      <button class="btn" @click="goOta">OTA 升级</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';
const pages = getCurrentPages();
const current = pages[pages.length - 1];
const sn = ref(current?.options?.sn || 'SN-WEB-0001');
function goControl() { uni.navigateTo({ url: `/pages/device/control?sn=${sn.value}` }); }
function goShadow() { uni.navigateTo({ url: `/pages/device/shadow?sn=${sn.value}` }); }
function goOta() { uni.navigateTo({ url: `/pages/device/ota?sn=${sn.value}` }); }
</script>
