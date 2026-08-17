<template>
  <view class="wrap">
  <view class="page">
    <!-- 门店栏 -->
    <view class="shop-bar" @click="goShopList">
      <text class="shop-bar-name">🏪 {{ shop.name || cart.shopName || 'EatNow' }}</text>
      <text class="shop-bar-switch">切换门店 ›</text>
    </view>
    <!-- 就餐模式栏 -->
    <view class="mode-bar">
      <view class="mode-left" @click="switchMode">
        <text class="mode-icon">{{ modeIcon }}</text>
        <view class="mode-texts">
          <text class="mode-text">{{ modeText }}</text>
          <text class="mode-sub">{{ modeSub }}</text>
        </view>
      </view>
      <view class="mode-switch" @click="switchMode">切换 ›</view>
    </view>

    <view v-if="closed" class="closed-banner">
      <text>🌙 门店已打烊，暂不接单</text>
      <text v-if="shop.businessHours" class="closed-hours">营业时间 {{ shop.businessHours }}</text>
    </view>

    <!-- 双栏菜单 -->
    <view class="body">
      <scroll-view scroll-y class="cate-list" :scroll-into-view="cateScrollId" scroll-with-animation>
        <view
          v-for="c in categories"
          :key="c.id"
          :id="'cn-' + c.id"
          class="cate-item"
          :class="{ active: activeCateId === c.id }"
          @click="tapCate(c)"
        >
          <text class="cate-name">{{ c.name }}</text>
          <text v-if="cateCount(c) > 0" class="cate-badge">{{ cateCount(c) }}</text>
        </view>
        <view class="cate-space" />
      </scroll-view>

      <scroll-view
        scroll-y
        class="item-list"
        :scroll-into-view="itemScrollId"
        scroll-with-animation
        @scroll="onItemScroll"
      >
        <view v-if="loaded && !categories.length" class="empty">
          <text class="empty-icon">🍽️</text>
          <text class="empty-text">暂无在售商品</text>
        </view>
        <view v-for="c in categories" :key="c.id" :id="'cate-' + c.id" class="cate-block">
          <view class="cate-title">{{ c.name }}</view>
          <view v-for="it in c.items" :key="it.kind + '-' + it.id" class="dish" :class="{ soldout: it.stock === 0 }">
            <image class="dish-img" :src="imgUrl(it.image)" mode="aspectFill" lazy-load />
            <view class="dish-info">
              <text class="dish-name">{{ it.name }}</text>
              <text class="dish-desc">{{ it.description || (it.kind === 'setmeal' ? setmealText(it) : '') }}</text>
              <view class="dish-meta">
                <text class="dish-sales">月售 {{ it.sales || 0 }}</text>
                <text v-if="it.stock !== null && it.stock !== undefined && it.stock > 0" class="dish-stock">仅剩 {{ it.stock }} 份</text>
                <text v-if="it.isRecommend === 1" class="dish-tag">招牌</text>
              </view>
              <view class="dish-bottom">
                <text class="price dish-price">{{ yuan(it.price) }}</text>
                <view v-if="it.stock === 0" class="soldout-btn">售罄</view>
                <view v-else-if="it.flavors && it.flavors.length" class="spec-btn" :class="{ disabled: closed }" @click="openFlavor(it)">
                  选规格
                  <text v-if="qtyOf(it)" class="spec-badge">{{ qtyOf(it) }}</text>
                </view>
                <view v-else class="stepper">
                  <view v-if="qtyOf(it) > 0" class="step-btn minus" @click="minusItem(it)">−</view>
                  <text v-if="qtyOf(it) > 0" class="step-num">{{ qtyOf(it) }}</text>
                  <view class="step-btn plus" :class="{ disabled: closed }" @click="plusItem(it)">+</view>
                </view>
              </view>
            </view>
          </view>
        </view>
        <view class="list-bottom-space" />
      </scroll-view>
    </view>
  </view>

  <!-- 购物车弹层 -->
  <view v-if="cartVisible" class="cart-mask" @click="cartVisible = false" @touchmove.stop.prevent>
    <view class="cart-panel" @click.stop>
      <view class="cart-head">
        <text class="cart-head-title">已选商品（{{ cart.count }}）</text>
        <text class="cart-clear" @click="clearCart">🗑️ 清空</text>
      </view>
      <scroll-view scroll-y class="cart-body">
        <view v-if="!cart.items.length" class="cart-empty">购物车是空的</view>
        <view v-for="it in cart.items" :key="it.key" class="cart-item">
          <image v-if="it.image" class="cart-img" :src="imgUrl(it.image)" mode="aspectFill" />
          <view class="cart-info">
            <text class="cart-name">{{ it.name }}</text>
            <text v-if="it.flavor" class="cart-flavor">{{ it.flavor }}</text>
            <text class="price cart-item-price">{{ yuan(it.price) }}</text>
          </view>
          <view class="stepper">
            <view class="step-btn minus" @click="cart.minus(it.key)">−</view>
            <text class="step-num">{{ it.number }}</text>
            <view class="step-btn plus" @click="plusCartItem(it)">+</view>
          </view>
        </view>
      </scroll-view>
    </view>
  </view>

  <!-- 底部购物车栏 -->
  <view class="cart-bar" :class="{ 'is-empty': cart.count === 0 }">
    <view class="cart-icon-wrap" @click="toggleCart">
      <text class="cart-icon">🛒</text>
      <text v-if="cart.count" class="cart-badge">{{ cart.count > 99 ? '99+' : cart.count }}</text>
    </view>
    <view class="cart-total" @click="toggleCart">
      <template v-if="cart.count">
        <text class="cart-price">{{ yuan(cart.totalPrice) }}</text>
        <text class="cart-sub">{{ feeHint }}</text>
      </template>
      <text v-else class="cart-empty-text">购物车是空的</text>
    </view>
    <view class="checkout-btn" :class="{ disabled: !canCheckout }" @click="goCheckout">{{ checkoutText }}</view>
  </view>

  <FlavorPopup v-model:visible="flavorVisible" :item="flavorItem" />
  </view>
</template>

<script setup>
import { ref, computed, nextTick, getCurrentInstance } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import FlavorPopup from '@/components/FlavorPopup.vue'
import { getMenu } from '@/api/menu'
import { getShopConfig, getTableById } from '@/api/shop'
import { useCartStore } from '@/store/cart'
import { ensureLogin } from '@/store/user'
import { imgUrl } from '@/utils/request'
import { yuan } from '@/utils/format'
import { pickTable } from '@/utils/table'

const instance = getCurrentInstance()
const cart = useCartStore()

const shop = ref({})
const categories = ref([])
const loaded = ref(false)
const activeCateId = ref('')
const cateScrollId = ref('')
const itemScrollId = ref('')
const cartVisible = ref(false)
const flavorVisible = ref(false)
const flavorItem = ref({})

let blockTops = [] // [{id, top}] 右侧各分类块相对滚动容器顶部的偏移
let currentScrollTop = 0
let lockUntil = 0

// 门店配置加载成功且 openStatus != 1 视为打烊（配置加载失败时不拦截，由后端兜底）
const closed = computed(() => loaded.value && shop.value.openStatus !== undefined && shop.value.openStatus !== 1)

const modeIcon = computed(() => ({ 1: '🍽️', 2: '🛵', 3: '🥡' })[cart.orderType] || '🍽️')
const modeText = computed(() => {
  if (cart.orderType === 1) return cart.tableNo ? `堂食 · ${cart.tableNo}` : '堂食 · 未选桌'
  if (cart.orderType === 2) return '外卖'
  return '到店自取'
})
const modeSub = computed(() => {
  if (cart.orderType === 1) return cart.tableNo ? '扫码桌台，餐品直接上桌' : '点击选择桌号'
  if (cart.orderType === 2) {
    const min = Number(shop.value.minDeliveryAmount || 0)
    const fee = Number(shop.value.deliveryFee || 0)
    return `满 ${min} 元起送 · 配送费 ${yuan(fee)}`
  }
  return '到店凭取餐号取餐'
})
const feeHint = computed(() => {
  if (cart.orderType === 2) {
    const min = Number(shop.value.minDeliveryAmount || 0)
    if (min > 0 && cart.totalPrice < min) return `差 ${yuan(min - cart.totalPrice)} 起送`
    return `另需配送费 ${yuan(shop.value.deliveryFee || 0)}`
  }
  if (cart.orderType === 3 && Number(shop.value.packingFee || 0) > 0) return `另需打包费 ${yuan(shop.value.packingFee)}`
  return ''
})
const canCheckout = computed(() => cart.count > 0 && !closed.value)
const checkoutText = computed(() => {
  if (closed.value) return '已打烊'
  if (cart.count === 0) return '去结算'
  if (cart.orderType === 2 && cart.totalPrice < Number(shop.value.minDeliveryAmount || 0)) return '未达起送'
  return '去结算'
})

function setmealText(it) {
  return (it.setmealDishes || []).map((d) => `${d.name}×${d.copies}`).join(' ')
}

/** 购物车中该商品的总数量（跨口味） */
function qtyOf(it) {
  return cart.items
    .filter((c) => c.kind === it.kind && String(it.kind === 'setmeal' ? c.setmealId : c.dishId) === String(it.id))
    .reduce((n, c) => n + c.number, 0)
}
function cateCount(c) {
  return (c.items || []).reduce((n, it) => n + qtyOf(it), 0)
}

// ---------- 数据加载 ----------
let loadedShopId = null
async function loadData() {
  const shopId = String(cart.shopId)
  if (loadedShopId !== shopId) {
    // 门店变化：清空旧菜单，重置分类联动
    categories.value = []
    activeCateId.value = ''
    blockTops = []
  }
  loadedShopId = shopId
  try {
    const [cfg, menu] = await Promise.all([getShopConfig(), getMenu()])
    shop.value = cfg || {}
    categories.value = menu || []
    // 记录门店名（扫码 / 首次进入时可能还没有）
    if (cfg && cfg.id !== undefined && cfg.id !== null) cart.setShop({ id: cfg.id, name: cfg.name })
    cart.reconcile(categories.value)
    if (!activeCateId.value && categories.value.length) activeCateId.value = categories.value[0].id
    loaded.value = true
    measure()
  } catch (e) {
    loaded.value = true
  }
}

function measure() {
  nextTick(() => {
    setTimeout(() => {
      const q = uni.createSelectorQuery().in(instance && instance.proxy)
      q.select('.item-list').boundingClientRect()
      q.selectAll('.cate-block').boundingClientRect()
      q.exec((res) => {
        const listRect = res && res[0]
        const blocks = (res && res[1]) || []
        if (!listRect || !blocks.length) return
        blockTops = blocks.map((b, i) => ({
          id: categories.value[i] ? categories.value[i].id : '',
          top: b.top - listRect.top + currentScrollTop,
        }))
      })
    }, 80)
  })
}

onLoad(async (options) => {
  const opts = options || {}
  // 桌台二维码：pages/menu/menu?shopId=1&tableId=1 —— 先切门店（清空购物车），再进桌台
  if (opts.shopId && String(opts.shopId) !== String(cart.shopId)) {
    cart.setShop({ id: opts.shopId })
    await cart.loadShopInfo()
    if (cart.shopName) uni.showToast({ title: `已切换到 ${cart.shopName}`, icon: 'none' })
  }
  if (opts.tableId) {
    try {
      const t = await getTableById(opts.tableId)
      cart.setMode(1, t.id, t.tableNo)
      uni.showToast({ title: `已进入 ${t.tableNo} 桌`, icon: 'none' })
    } catch (e) {
      // 桌台不存在：wrapper 已 toast，保持原模式
    }
  } else if (opts.mode) {
    const m = Number(opts.mode)
    if (m === 2 || m === 3) cart.setMode(m)
  }
})

onShow(() => {
  // 登录态且本地购物车为空：拉取服务端购物车（跨设备 / 重新登录后恢复）
  if (uni.getStorageSync('eatnow_token') && !cart.items.length) cart.syncFromServer()
  loadData()
})

// ---------- 分类联动 ----------
function tapCate(c) {
  lockUntil = Date.now() + 800
  activeCateId.value = c.id
  itemScrollId.value = ''
  nextTick(() => {
    itemScrollId.value = 'cate-' + c.id
  })
}

function onItemScroll(e) {
  currentScrollTop = e.detail.scrollTop
  if (Date.now() < lockUntil || !blockTops.length) return
  const st = currentScrollTop + 6
  let cur = blockTops[0].id
  for (const b of blockTops) {
    if (b.top <= st) cur = b.id
    else break
  }
  if (cur && cur !== activeCateId.value) {
    activeCateId.value = cur
    cateScrollId.value = 'cn-' + cur
  }
}

// ---------- 加购 ----------
function guardOpen() {
  if (closed.value) {
    uni.showToast({ title: '门店已打烊，暂不接单', icon: 'none' })
    return false
  }
  return true
}

function plusItem(it) {
  if (!guardOpen()) return
  if (it.stock !== null && it.stock !== undefined && qtyOf(it) + 1 > it.stock) {
    uni.showToast({ title: `库存不足，仅剩 ${it.stock} 份`, icon: 'none' })
    return
  }
  cart.add({
    kind: it.kind,
    dishId: it.kind === 'dish' ? it.id : undefined,
    setmealId: it.kind === 'setmeal' ? it.id : undefined,
    name: it.name,
    image: it.image,
    price: it.price,
  })
}

function minusItem(it) {
  const key = cart.keyOf(it.kind, it.id, '')
  const exist = cart.items.find((c) => c.key === key)
  if (exist) {
    cart.minus(key)
  } else {
    // 没有无口味项，则减少最后一个同商品口味项
    const same = cart.items.filter((c) => c.kind === it.kind && String(it.kind === 'setmeal' ? c.setmealId : c.dishId) === String(it.id))
    if (same.length) cart.minus(same[same.length - 1].key)
  }
}

function plusCartItem(it) {
  // 购物车弹层里的 +，需校验库存
  const menuItem = findMenuItem(it)
  if (menuItem && menuItem.stock !== null && menuItem.stock !== undefined && qtyOf(menuItem) + 1 > menuItem.stock) {
    uni.showToast({ title: `库存不足，仅剩 ${menuItem.stock} 份`, icon: 'none' })
    return
  }
  cart.plus(it.key)
}

function findMenuItem(cartItem) {
  for (const c of categories.value) {
    for (const it of c.items || []) {
      if (it.kind === cartItem.kind && String(it.id) === String(cartItem.kind === 'setmeal' ? cartItem.setmealId : cartItem.dishId)) return it
    }
  }
  return null
}

function openFlavor(it) {
  if (!guardOpen()) return
  flavorItem.value = it
  flavorVisible.value = true
}

// ---------- 购物车 ----------
function toggleCart() {
  if (!cart.count) {
    cartVisible.value = false
    return
  }
  cartVisible.value = !cartVisible.value
}

function clearCart() {
  uni.showModal({
    title: '清空购物车',
    content: '确定清空已选商品吗？',
    confirmColor: '#ff6b35',
    success: (res) => {
      if (res.confirm) {
        cart.clear()
        cartVisible.value = false
      }
    },
  })
}

function goShopList() {
  uni.navigateTo({ url: '/pages/shop/list' })
}

async function switchMode() {
  uni.showActionSheet({
    itemList: ['🍽️ 堂食（扫码 / 输入桌号）', '🛵 外卖', '🥡 到店自取'],
    success: async (res) => {
      if (res.tapIndex === 0) {
        const table = await pickTable()
        if (table) {
          cart.setMode(1, table.id, table.tableNo)
          uni.showToast({ title: `已选桌台 ${table.tableNo}`, icon: 'none' })
        }
      } else if (res.tapIndex === 1) {
        cart.setMode(2)
      } else if (res.tapIndex === 2) {
        cart.setMode(3)
      }
    },
  })
}

async function goCheckout() {
  if (closed.value) {
    uni.showToast({ title: '门店已打烊，暂不接单', icon: 'none' })
    return
  }
  if (!cart.count) {
    uni.showToast({ title: '请先选择商品', icon: 'none' })
    return
  }
  if (cart.orderType === 2) {
    const min = Number(shop.value.minDeliveryAmount || 0)
    if (cart.totalPrice < min) {
      uni.showToast({ title: `外卖满 ${min} 元起送`, icon: 'none' })
      return
    }
  }
  if (cart.orderType === 1 && !cart.tableId) {
    const table = await pickTable()
    if (!table) return
    cart.setMode(1, table.id, table.tableNo)
  }
  if (!ensureLogin()) return
  cartVisible.value = false
  uni.navigateTo({ url: '/pages/order/checkout' })
}
</script>

<style scoped>
.page {
  height: calc(100vh - var(--window-top) - var(--window-bottom));
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 门店栏 */
.shop-bar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 10rpx 24rpx; background: #fff7f2; font-size: 24rpx;
}
.shop-bar-name { color: #333; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; min-width: 0; }
.shop-bar-switch { color: #ff6b35; flex-shrink: 0; margin-left: 12rpx; }

/* 模式栏 */
.mode-bar {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16rpx 24rpx;
  background: #fff;
  border-bottom: 1rpx solid #f0f0f0;
}
.mode-left { display: flex; align-items: center; flex: 1; min-width: 0; }
.mode-icon { font-size: 44rpx; margin-right: 16rpx; }
.mode-texts { display: flex; flex-direction: column; min-width: 0; }
.mode-text { font-size: 30rpx; font-weight: bold; color: #333; }
.mode-sub { font-size: 22rpx; color: #999; margin-top: 4rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.mode-switch { font-size: 24rpx; color: #ff6b35; padding: 8rpx 20rpx; border: 1rpx solid #ff6b35; border-radius: 28rpx; flex-shrink: 0; }

.closed-banner {
  background: #fff7e6; color: #d46b08; font-size: 24rpx;
  padding: 12rpx 24rpx; display: flex; justify-content: space-between; align-items: center;
}
.closed-hours { color: #ad6800; }

/* 双栏 */
.body { flex: 1; display: flex; min-height: 0; }
.cate-list { width: 180rpx; height: 100%; background: #f5f6f8; flex-shrink: 0; }
.cate-item {
  position: relative;
  padding: 30rpx 16rpx;
  font-size: 26rpx; color: #555;
  text-align: center;
  border-left: 6rpx solid transparent;
}
.cate-item.active { background: #fff; color: #ff6b35; font-weight: bold; border-left-color: #ff6b35; }
.cate-name { display: block; word-break: break-all; }
.cate-badge {
  position: absolute; top: 14rpx; right: 10rpx;
  min-width: 30rpx; height: 30rpx; line-height: 30rpx; padding: 0 6rpx;
  border-radius: 15rpx; background: #ff4d4f; color: #fff; font-size: 18rpx; text-align: center; font-weight: normal;
}
.cate-space { height: 200rpx; }
.item-list { flex: 1; height: 100%; background: #fff; }
.cate-title { font-size: 26rpx; color: #999; padding: 20rpx 20rpx 6rpx; font-weight: 500; }
.dish { display: flex; padding: 20rpx; }
.dish.soldout .dish-img { opacity: 0.5; }
.dish-img { width: 170rpx; height: 170rpx; border-radius: 12rpx; background: #f5f6f8; flex-shrink: 0; }
.dish-info { flex: 1; margin-left: 20rpx; min-width: 0; display: flex; flex-direction: column; }
.dish-name { font-size: 30rpx; color: #333; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.dish-desc { font-size: 22rpx; color: #999; margin-top: 6rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.dish-meta { display: flex; align-items: center; margin-top: 6rpx; }
.dish-sales { font-size: 22rpx; color: #999; }
.dish-stock { font-size: 20rpx; color: #fa8c16; margin-left: 12rpx; }
.dish-tag { font-size: 18rpx; color: #ff6b35; border: 1rpx solid #ff6b35; border-radius: 6rpx; padding: 0 8rpx; margin-left: 12rpx; }
.dish-bottom { display: flex; align-items: center; justify-content: space-between; margin-top: auto; padding-top: 8rpx; }
.dish-price { font-size: 32rpx; }
.soldout-btn { font-size: 22rpx; color: #999; background: #f0f0f0; border-radius: 24rpx; padding: 6rpx 20rpx; }
.spec-btn {
  position: relative;
  font-size: 22rpx; color: #fff; background: #ff6b35;
  border-radius: 24rpx; padding: 8rpx 20rpx;
}
.spec-btn.disabled { background: #ccc; }
.spec-badge {
  position: absolute; top: -12rpx; right: -10rpx;
  min-width: 30rpx; height: 30rpx; line-height: 30rpx; padding: 0 6rpx;
  border-radius: 15rpx; background: #ff4d4f; color: #fff; font-size: 18rpx; text-align: center;
  border: 2rpx solid #fff; box-sizing: content-box;
}
.stepper { display: flex; align-items: center; }
.step-btn {
  width: 48rpx; height: 48rpx; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: 32rpx; line-height: 1;
}
.step-btn.minus { border: 1rpx solid #ff6b35; color: #ff6b35; background: #fff; }
.step-btn.plus { background: #ff6b35; color: #fff; }
.step-btn.plus.disabled { background: #ccc; }
.step-num { min-width: 56rpx; text-align: center; font-size: 28rpx; color: #333; }
.list-bottom-space { height: 220rpx; }
.empty { padding: 120rpx 0; display: flex; flex-direction: column; align-items: center; color: #bbb; }
.empty-icon { font-size: 80rpx; }
.empty-text { font-size: 26rpx; margin-top: 16rpx; }

/* 购物车弹层 */
.cart-mask {
  position: fixed; left: 0; right: 0; top: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.5); z-index: 900;
}
.cart-panel {
  position: absolute; left: 0; right: 0;
  bottom: calc(var(--window-bottom) + 130rpx);
  background: #fff; border-radius: 24rpx 24rpx 0 0;
  max-height: 60vh; display: flex; flex-direction: column;
  animation: slideUp 0.2s ease-out;
}
@keyframes slideUp { from { transform: translateY(40rpx); opacity: 0; } to { transform: translateY(0); opacity: 1; } }
.cart-head { display: flex; align-items: center; justify-content: space-between; padding: 24rpx 30rpx; border-bottom: 1rpx solid #f0f0f0; }
.cart-head-title { font-size: 28rpx; font-weight: bold; color: #333; }
.cart-clear { font-size: 24rpx; color: #999; }
.cart-body { flex: 1; min-height: 0; max-height: 50vh; }
.cart-empty { text-align: center; color: #bbb; font-size: 26rpx; padding: 60rpx 0; }
.cart-item { display: flex; align-items: center; padding: 20rpx 30rpx; border-bottom: 1rpx solid #f5f5f5; }
.cart-img { width: 90rpx; height: 90rpx; border-radius: 10rpx; background: #f5f6f8; flex-shrink: 0; margin-right: 16rpx; }
.cart-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.cart-name { font-size: 28rpx; color: #333; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cart-flavor { font-size: 22rpx; color: #999; margin-top: 4rpx; }
.cart-item-price { font-size: 28rpx; margin-top: 4rpx; }

/* 底部购物车栏 */
.cart-bar {
  position: fixed; left: 20rpx; right: 20rpx;
  bottom: calc(var(--window-bottom) + 16rpx);
  height: 100rpx;
  background: #2b2b2b;
  border-radius: 50rpx;
  display: flex; align-items: center;
  z-index: 950;
  box-shadow: 0 8rpx 24rpx rgba(0, 0, 0, 0.2);
}
.cart-icon-wrap {
  position: relative;
  width: 108rpx; height: 108rpx; border-radius: 50%;
  background: linear-gradient(135deg, #ff8f5a, #ff6b35);
  display: flex; align-items: center; justify-content: center;
  margin-left: -4rpx; margin-top: -24rpx;
  box-shadow: 0 6rpx 16rpx rgba(255, 107, 53, 0.4);
  flex-shrink: 0;
}
.is-empty .cart-icon-wrap { background: #555; box-shadow: none; }
.cart-icon { font-size: 52rpx; }
.cart-badge {
  position: absolute; top: 0; right: 0;
  min-width: 36rpx; height: 36rpx; line-height: 36rpx; padding: 0 8rpx;
  border-radius: 18rpx; background: #ff4d4f; color: #fff; font-size: 20rpx; text-align: center;
  border: 2rpx solid #fff; box-sizing: border-box;
}
.cart-total { flex: 1; margin-left: 20rpx; display: flex; flex-direction: column; min-width: 0; }
.cart-price { color: #fff; font-size: 36rpx; font-weight: bold; }
.cart-sub { color: #bbb; font-size: 20rpx; margin-top: 2rpx; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cart-empty-text { color: #999; font-size: 26rpx; }
.checkout-btn {
  height: 100rpx; line-height: 100rpx; padding: 0 44rpx;
  background: linear-gradient(135deg, #ff8f5a, #ff6b35);
  color: #fff; font-size: 30rpx; font-weight: bold;
  border-radius: 0 50rpx 50rpx 0;
  flex-shrink: 0;
}
.checkout-btn.disabled { background: #555; color: #aaa; }
</style>
