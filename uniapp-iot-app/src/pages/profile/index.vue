<template>
  <view class="container">
    <view class="card">
      <view class="title">我的</view>
      <view class="desc">用户：demo</view>
      <view class="desc">角色：家长账号</view>
      <button class="btn" @click="logout">退出登录</button>
    </view>
  </view>
</template>

<script setup>
function logout() {
  uni.clearStorageSync();
  uni.reLaunch({ url: '/pages/auth/login' });
}
</script>
