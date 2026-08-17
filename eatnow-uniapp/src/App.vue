<script>
import { useCartStore } from '@/store/cart'

export default {
  onLaunch() {
    console.log('EatNow App Launch')
    // 首次启动（本地无门店名）：拉取当前门店配置并记录门店名，供各页面展示
    try {
      const cart = useCartStore()
      if (!cart.shopName) cart.loadShopInfo()
    } catch (e) {
      // ignore
    }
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
