<template>
  <view class="container">
    <view class="card">
      <view class="title">OTA 升级</view>
      <view class="desc">模拟检查新版本、下载、SHA256 校验、RSA 验签、安装和结果上报。</view>
      <view class="desc">当前版本：1.0.0</view>
      <view class="desc">目标版本：1.1.0</view>
      <button class="btn" type="primary" @click="startOta">开始升级</button>
    </view>
    <view class="card">
      <view class="sub-title">升级状态</view>
      <view class="code">{{ status }}</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const status = ref('IDLE');
function startOta() {
  const steps = ['DOWNLOADING', 'VERIFYING_SHA256', 'VERIFYING_SIGNATURE', 'INSTALLING', 'SUCCESS'];
  let index = 0;
  status.value = steps[index];
  const timer = setInterval(() => {
    index += 1;
    status.value = steps[index] || 'SUCCESS';
    if (index >= steps.length - 1) {
      clearInterval(timer);
      uni.showToast({ title: '升级成功', icon: 'success' });
    }
  }, 700);
}
</script>
