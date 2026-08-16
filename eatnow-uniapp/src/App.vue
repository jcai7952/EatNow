<script>
export default {
  onLaunch() {
    console.log('EatNow App Launch')
  },
}
</script>

<style>
/* 全局样式 */
page {
  background-color: #f5f6f8;
  font-family: -apple-system, "Segoe UI", "Microsoft YaHei", sans-serif;
  color: #333;
}
.row { display: flex; align-items: center; }
.primary-color { color: #ff6b35; }
.price { color: #ff4d4f; font-weight: bold; }
.btn-primary {
  background: linear-gradient(135deg, #ff8f5a, #ff6b35);
  color: #fff;
  border: none;
}
.btn-primary::after { border: none; }
.card {
  background: #fff;
  border-radius: 16rpx;
  margin: 20rpx;
  overflow: hidden;
}
</style>
