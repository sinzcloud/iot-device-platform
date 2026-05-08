<template>
  <view class="container">
    <view class="card">
      <view class="title">添加设备</view>
      <view class="desc">扫码或手动输入设备 SN，然后进入配网和绑定流程。</view>
      <input class="input" v-model="sn" placeholder="设备 SN，例如 SN-WEB-0001" />
      <button class="btn" @click="scan">模拟扫码</button>
      <button class="btn" type="primary" @click="next">下一步：配网</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const sn = ref('SN-WEB-0001');

function scan() {
  sn.value = 'SN-WEB-0001';
  uni.showToast({ title: '扫码成功', icon: 'success' });
}

function next() {
  uni.navigateTo({ url: `/pages/device/config?sn=${sn.value}` });
}
</script>
