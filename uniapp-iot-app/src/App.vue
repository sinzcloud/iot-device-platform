<script>
export default {
  onLaunch() {
    console.log('IoT UniApp launched');
  }
};
</script>

<style>
html,
body,
#app {
  width: 100%;
  min-height: 100%;
  margin: 0;
}
page {
  min-height: 100vh;
  background: #f5f7fb;
  color: #1f2937;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif;
}
.container {
  min-height: 100vh;
  padding: 24rpx;
  box-sizing: border-box;
}
.card {
  background: #ffffff;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 8rpx 28rpx rgba(15, 23, 42, 0.08);
}
.title {
  font-size: 40rpx;
  font-weight: 700;
  margin-bottom: 12rpx;
}
.sub-title {
  font-size: 30rpx;
  font-weight: 600;
  margin-bottom: 16rpx;
}
.desc {
  color: #64748b;
  font-size: 26rpx;
  line-height: 1.7;
}
.input {
  height: 84rpx;
  border: 1px solid #dbe3ef;
  border-radius: 14rpx;
  padding: 0 20rpx;
  margin: 16rpx 0;
  background: #fff;
  box-sizing: border-box;
}
.btn {
  margin-top: 18rpx;
}
.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20rpx;
}
.badge {
  padding: 6rpx 16rpx;
  border-radius: 999rpx;
  background: #dcfce7;
  color: #166534;
  font-size: 24rpx;
}
.badge.offline {
  background: #fee2e2;
  color: #991b1b;
}
.code {
  background: #0f172a;
  color: #e2e8f0;
  border-radius: 16rpx;
  padding: 20rpx;
  font-size: 24rpx;
  line-height: 1.6;
  word-break: break-all;
}
</style>
