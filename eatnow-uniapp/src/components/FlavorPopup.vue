<template>
  <view v-if="visible" class="mask" @click="close" @touchmove.stop.prevent>
    <view class="panel" @click.stop>
      <view class="head">
        <image v-if="item.image" class="head-img" :src="imgUrl(item.image)" mode="aspectFill" />
        <view v-else class="head-img head-img--empty">🍽️</view>
        <view class="head-info">
          <text class="head-name">{{ item.name }}</text>
          <text class="head-desc" v-if="item.description">{{ item.description }}</text>
          <text class="price head-price">{{ yuan(item.price) }}</text>
        </view>
        <text class="close" @click="close">✕</text>
      </view>

      <scroll-view scroll-y class="body">
        <view v-for="(g, gi) in flavors" :key="g.name" class="group">
          <text class="g-name">{{ g.name }}</text>
          <view class="chips">
            <view
              v-for="v in g.value"
              :key="v"
              class="chip"
              :class="{ on: selected[gi] === v }"
              @click="pick(gi, v)"
            >{{ v }}</view>
          </view>
        </view>
        <view v-if="item.setmealDishes && item.setmealDishes.length" class="group">
          <text class="g-name">套餐内容</text>
          <view class="setmeal-list">
            <text v-for="(d, i) in item.setmealDishes" :key="i" class="setmeal-dish">{{ d.name }} ×{{ d.copies }}</text>
          </view>
        </view>
      </scroll-view>

      <view class="foot">
        <view class="sel-text" v-if="flavorText">已选：{{ flavorText }}</view>
        <view class="foot-row">
          <text class="price total">{{ yuan(Number(item.price) * number) }}</text>
          <view class="stepper">
            <view class="step-btn" :class="{ disabled: number <= 1 }" @click="number > 1 && number--">−</view>
            <text class="step-num">{{ number }}</text>
            <view class="step-btn plus" @click="plus">+</view>
          </view>
        </view>
        <button class="btn-primary add-btn" @click="confirm">加入购物车</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useCartStore } from '@/store/cart'
import { imgUrl } from '@/utils/request'
import { yuan } from '@/utils/format'

const props = defineProps({
  visible: { type: Boolean, default: false },
  item: { type: Object, default: () => ({}) },
})
const emit = defineEmits(['update:visible', 'added'])

const cart = useCartStore()
const selected = ref([])
const number = ref(1)

const flavors = computed(() => (props.item && props.item.flavors) || [])
const flavorText = computed(() => selected.value.filter(Boolean).join(','))

/** 购物车中该商品（所有口味）已有数量 */
const inCart = computed(() => {
  const it = props.item
  if (!it) return 0
  return cart.items
    .filter((c) => c.kind === it.kind && String(it.kind === 'setmeal' ? c.setmealId : c.dishId) === String(it.id))
    .reduce((n, c) => n + c.number, 0)
})

watch(
  () => props.visible,
  (v) => {
    if (v) {
      selected.value = flavors.value.map((g) => (g.value && g.value.length ? g.value[0] : ''))
      number.value = 1
    }
  }
)

function pick(gi, v) {
  selected.value[gi] = v
}

function plus() {
  const stock = props.item.stock
  if (stock !== null && stock !== undefined && inCart.value + number.value + 1 > stock) {
    uni.showToast({ title: `库存不足，仅剩 ${Math.max(stock - inCart.value, 0)} 份`, icon: 'none' })
    return
  }
  number.value++
}

function close() {
  emit('update:visible', false)
}

function confirm() {
  const it = props.item
  const stock = it.stock
  if (stock !== null && stock !== undefined && inCart.value + number.value > stock) {
    uni.showToast({ title: `库存不足，仅剩 ${Math.max(stock - inCart.value, 0)} 份`, icon: 'none' })
    return
  }
  cart.add({
    kind: it.kind,
    dishId: it.kind === 'dish' ? it.id : undefined,
    setmealId: it.kind === 'setmeal' ? it.id : undefined,
    name: it.name,
    image: it.image,
    price: it.price,
    flavor: flavorText.value,
    number: number.value,
  })
  uni.showToast({ title: '已加入购物车', icon: 'none' })
  emit('added', { item: it, flavor: flavorText.value, number: number.value })
  close()
}
</script>

<style scoped>
.mask {
  position: fixed;
  left: 0; right: 0; top: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.5);
  z-index: 999;
  display: flex;
  align-items: flex-end;
}
.panel {
  width: 100%;
  background: #fff;
  border-radius: 24rpx 24rpx 0 0;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  max-height: 80vh;
  display: flex;
  flex-direction: column;
  animation: slideUp 0.25s ease-out;
}
@keyframes slideUp {
  from { transform: translateY(100%); }
  to { transform: translateY(0); }
}
.head {
  display: flex;
  padding: 30rpx;
  border-bottom: 1rpx solid #f0f0f0;
  position: relative;
}
.head-img {
  width: 160rpx; height: 160rpx;
  border-radius: 12rpx;
  flex-shrink: 0;
  background: #f5f6f8;
}
.head-img--empty { display: flex; align-items: center; justify-content: center; font-size: 60rpx; }
.head-info { flex: 1; margin-left: 20rpx; display: flex; flex-direction: column; justify-content: space-between; padding-right: 50rpx; }
.head-name { font-size: 32rpx; font-weight: bold; color: #333; }
.head-desc { font-size: 24rpx; color: #999; margin-top: 6rpx; overflow: hidden; text-overflow: ellipsis; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.head-price { font-size: 32rpx; margin-top: 8rpx; }
.close {
  position: absolute; right: 24rpx; top: 20rpx;
  width: 56rpx; height: 56rpx; line-height: 56rpx; text-align: center;
  color: #999; font-size: 30rpx; border-radius: 50%; background: #f5f6f8;
}
.body { flex: 1; min-height: 0; max-height: 46vh; padding: 10rpx 30rpx; box-sizing: border-box; }
.group { padding: 20rpx 0; }
.g-name { font-size: 28rpx; color: #333; font-weight: 500; }
.chips { display: flex; flex-wrap: wrap; margin-top: 16rpx; }
.chip {
  padding: 10rpx 28rpx;
  border-radius: 30rpx;
  background: #f5f6f8;
  color: #555;
  font-size: 26rpx;
  margin: 0 16rpx 16rpx 0;
  border: 1rpx solid transparent;
}
.chip.on { background: #fff3ed; color: #ff6b35; border-color: #ff6b35; }
.setmeal-list { display: flex; flex-wrap: wrap; margin-top: 12rpx; }
.setmeal-dish { font-size: 24rpx; color: #666; background: #f5f6f8; border-radius: 8rpx; padding: 6rpx 14rpx; margin: 0 12rpx 12rpx 0; }
.foot { padding: 16rpx 30rpx 0; border-top: 1rpx solid #f0f0f0; }
.sel-text { font-size: 24rpx; color: #999; margin-bottom: 12rpx; }
.foot-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 20rpx; }
.total { font-size: 36rpx; }
.stepper { display: flex; align-items: center; }
.step-btn {
  width: 52rpx; height: 52rpx; border-radius: 50%;
  border: 1rpx solid #ff6b35; color: #ff6b35;
  display: flex; align-items: center; justify-content: center;
  font-size: 32rpx; line-height: 1;
}
.step-btn.plus { background: #ff6b35; color: #fff; }
.step-btn.disabled { opacity: 0.4; }
.step-num { min-width: 60rpx; text-align: center; font-size: 30rpx; }
.add-btn { border-radius: 44rpx; height: 84rpx; line-height: 84rpx; font-size: 30rpx; }
</style>
