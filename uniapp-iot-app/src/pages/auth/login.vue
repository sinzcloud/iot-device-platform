<template>
  <view class="container">
    <view class="card">
      <view class="title">IoT App 模拟端</view>
      <view class="desc">模拟真实用户 App：注册登录、扫码绑定、配网、控制设备、查看影子、OTA 升级。</view>
      <input class="input" v-model="username" placeholder="用户名" />
      <input class="input" v-model="password" placeholder="密码" password />
      <button class="btn" type="primary" @click="login">登录并进入设备列表</button>
      <button class="btn" @click="goRegister">注册账号</button>
    </view>
    <view class="card">
      <view class="sub-title">演示账号</view>
      <view class="desc">用户名：demo，密码：123456。当前页面支持离线演示，后端启动后会自动对接接口。</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const username = ref('demo');
const password = ref('123456');

function login() {
  uni.setStorageSync('token', 'demo-token');
  uni.setStorageSync('userId', 'U-DEMO-001');
  uni.showToast({ title: '登录成功', icon: 'success' });
  uni.reLaunch({ url: '/pages/device/list' });
}

function goRegister() {
  uni.navigateTo({ url: '/pages/auth/register' });
}
</script>
