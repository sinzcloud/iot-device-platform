<template>
  <view class="container">
    <view class="card">
      <view class="title">设备影子</view>
      <view class="desc">reported 表示设备真实状态，desired 表示云端期望状态。</view>
    </view>
    <view class="card">
      <view class="sub-title">reported</view>
      <view class="code">{{ reported }}</view>
    </view>
    <view class="card">
      <view class="sub-title">desired</view>
      <view class="code">{{ desired }}</view>
    </view>
    <button class="btn" type="primary" @click="refresh">刷新影子</button>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const reported = ref(JSON.stringify({ power: 'on', volume: 30, firmware: '1.0.0' }, null, 2));
const desired = ref(JSON.stringify({ power: 'on', volume: 30 }, null, 2));
function refresh() {
  uni.showToast({ title: '已刷新', icon: 'success' });
}
</script>
