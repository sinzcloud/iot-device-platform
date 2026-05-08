<template>
  <view class="container">
    <view class="card">
      <view class="row">
        <view>
          <view class="title">我的设备</view>
          <view class="desc">用户侧设备管理入口</view>
        </view>
        <button size="mini" type="primary" @click="goAdd">添加设备</button>
      </view>
    </view>

    <view class="card" v-for="item in devices" :key="item.sn" @click="goDetail(item.sn)">
      <view class="row">
        <view>
          <view class="sub-title">{{ item.name }}</view>
          <view class="desc">SN：{{ item.sn }}</view>
          <view class="desc">固件：{{ item.version }}</view>
        </view>
        <view class="badge" :class="{ offline: item.status !== 'ONLINE' }">{{ item.status }}</view>
      </view>
    </view>

    <view class="card">
      <button class="btn" @click="refresh">刷新状态</button>
      <button class="btn" @click="goProfile">我的</button>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue';

const devices = ref([]);

function loadLocalDevices() {
  const saved = uni.getStorageSync('devices');
  if (saved && saved.length) {
    devices.value = saved;
    return;
  }
  devices.value = [
    { sn: 'SN-WEB-0001', name: '学习机设备', version: '1.0.0', status: 'ONLINE' }
  ];
  uni.setStorageSync('devices', devices.value);
}

function refresh() {
  loadLocalDevices();
  uni.showToast({ title: '已刷新', icon: 'success' });
}

function goAdd() {
  uni.navigateTo({ url: '/pages/device/add' });
}

function goDetail(sn) {
  uni.navigateTo({ url: `/pages/device/detail?sn=${sn}` });
}

function goProfile() {
  uni.navigateTo({ url: '/pages/profile/index' });
}

onMounted(loadLocalDevices);
</script>
