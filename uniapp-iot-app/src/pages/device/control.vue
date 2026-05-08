<template>
  <view class="container">
    <view class="card">
      <view class="title">设备控制</view>
      <view class="desc">通过后端 command 接口下发 MQTT 命令，设备执行后上报结果。</view>
      <view class="row">
        <text>电源</text>
        <switch :checked="power" @change="togglePower" />
      </view>
      <view style="height: 20rpx"></view>
      <text>音量：{{ volume }}</text>
      <slider :value="volume" min="0" max="100" @change="changeVolume" />
      <button class="btn" type="primary" @click="sendCommand">下发命令</button>
    </view>
    <view class="card">
      <view class="sub-title">最近命令</view>
      <view class="code">{{ lastCommand }}</view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue';

const power = ref(true);
const volume = ref(30);
const lastCommand = ref('等待操作');

function togglePower(e) {
  power.value = e.detail.value;
}
function changeVolume(e) {
  volume.value = e.detail.value;
}
function sendCommand() {
  lastCommand.value = JSON.stringify({ power: power.value ? 'on' : 'off', volume: volume.value }, null, 2);
  uni.showToast({ title: '命令已下发', icon: 'success' });
}
</script>
