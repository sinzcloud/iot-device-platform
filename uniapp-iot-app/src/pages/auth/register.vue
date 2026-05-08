<template>
  <view class="container">
    <view class="card">
      <view class="title">注册账号</view>
      <input class="input" v-model="username" placeholder="用户名" />
      <input class="input" v-model="password" placeholder="密码" password />
      <button class="btn" type="primary" @click="register">注册</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const username = ref('demo');
const password = ref('123456');

function register() {
  uni.showToast({ title: '注册成功', icon: 'success' });
  uni.navigateBack();
}
</script>
