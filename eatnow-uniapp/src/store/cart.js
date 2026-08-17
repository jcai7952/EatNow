import { defineStore } from 'pinia'
import { getShopConfig } from '@/api/shop'
import {
  getServerCart,
  serverCartAdd,
  serverCartRemove,
  serverCartClear,
  serverCartSync,
} from '@/api/cart'

const STORAGE_KEY = 'eatnow_cart'

function loadSaved() {
  return uni.getStorageSync(STORAGE_KEY) || {}
}

/** 是否登录（直接读缓存，避免与 user store 循环依赖） */
function isLogin() {
  return !!uni.getStorageSync('eatnow_token')
}

/** 静默执行服务端购物车请求：本地为准，失败忽略 */
function fire(p) {
  if (p && typeof p.catch === 'function') p.catch(() => {})
}

/** 本地购物车项 → 服务端 add / sync 载荷 */
function payloadOf(it, number) {
  return {
    dishId: it.kind === 'dish' ? it.dishId : undefined,
    setmealId: it.kind === 'setmeal' ? it.setmealId : undefined,
    flavor: it.flavor || undefined,
    number: number === undefined ? it.number : number,
  }
}

export const useCartStore = defineStore('cart', {
  state: () => {
    const saved = loadSaved()
    return {
      // [{key, kind, dishId|setmealId, name, image, price, flavor, number, serverId?}]
      items: saved.items || [],
      orderType: saved.orderType || 2, // 1堂食 2外卖 3自取
      tableId: saved.tableId || null,
      tableNo: saved.tableNo || '',
      // v2 门店上下文
      shopId: saved.shopId || 1,
      shopName: saved.shopName || '',
    }
  },
  getters: {
    count: (s) => s.items.reduce((n, it) => n + it.number, 0),
    totalPrice: (s) => s.items.reduce((sum, it) => sum + Number(it.price) * it.number, 0),
  },
  actions: {
    persist() {
      uni.setStorageSync(STORAGE_KEY, {
        items: this.items,
        orderType: this.orderType,
        tableId: this.tableId,
        tableNo: this.tableNo,
        shopId: this.shopId,
        shopName: this.shopName,
      })
    },
    keyOf(kind, id, flavor) {
      return `${kind}_${id}|${flavor || ''}`
    },

    // ---------- 门店 ----------
    /**
     * 设置当前门店 shop: {id, name?}
     * 切换到不同门店时清空购物车与就餐模式（服务端购物车按门店隔离，无需清理）
     */
    setShop(shop) {
      if (!shop || shop.id === undefined || shop.id === null || shop.id === '') return
      const changed = String(shop.id) !== String(this.shopId)
      this.shopId = shop.id
      if (shop.name !== undefined && shop.name !== null) this.shopName = shop.name || ''
      else if (changed) this.shopName = ''
      if (changed) {
        this.items = []
        this.orderType = 2
        this.tableId = null
        this.tableNo = ''
      }
      this.persist()
      return changed
    },
    /** 拉取当前门店配置并记录门店名（首次启动 / 扫码进入等无门店名时调用）；返回配置 */
    async loadShopInfo() {
      try {
        const cfg = await getShopConfig()
        if (cfg && cfg.id !== undefined && cfg.id !== null) {
          this.setShop({ id: cfg.id, name: cfg.name })
        } else if (cfg && cfg.name) {
          this.shopName = cfg.name
          this.persist()
        }
        return cfg
      } catch (e) {
        return null
      }
    },

    // ---------- 服务端同步 ----------
    /** 服务端 item → 本地结构 */
    fromServer(s) {
      const kind = s.setmealId ? 'setmeal' : 'dish'
      const id = kind === 'setmeal' ? s.setmealId : s.dishId
      const flavor = s.flavor || ''
      return {
        key: this.keyOf(kind, id, flavor),
        kind,
        dishId: kind === 'dish' ? String(id) : undefined,
        setmealId: kind === 'setmeal' ? String(id) : undefined,
        name: s.name,
        image: s.image,
        price: Number(s.price),
        flavor,
        number: Number(s.number) || 0,
        serverId: s.id,
      }
    },
    /** 用服务端列表整体替换本地（同 key 合并） */
    replaceWithServer(list) {
      const items = []
      ;(list || []).forEach((s) => {
        const it = this.fromServer(s)
        if (it.number <= 0) return
        const exist = items.find((x) => x.key === it.key)
        if (exist) exist.number += it.number
        else items.push(it)
      })
      this.items = items
      this.persist()
    },
    /** 只为本地项回填 serverId（不改数量，本地为准） */
    adoptServerIds(list) {
      if (!Array.isArray(list)) return
      list.forEach((s) => {
        const it = this.fromServer(s)
        const local = this.items.find((x) => x.key === it.key)
        if (local && s.id) local.serverId = s.id
      })
      this.persist()
    },
    /** 登录态下：拉取服务端购物车并替换本地（进入点餐页且本地为空时调用） */
    async syncFromServer() {
      if (!isLogin()) return
      try {
        const list = await getServerCart()
        this.replaceWithServer(list)
      } catch (e) {
        // 静默
      }
    },
    /** 登录后：把本地购物车合并上传，然后用合并结果替换本地 */
    async pushLocalToServer() {
      if (!isLogin()) return
      try {
        const items = this.items.filter((it) => !it.unmatched && (it.dishId || it.setmealId)).map((it) => payloadOf(it))
        const list = await serverCartSync(items)
        if (Array.isArray(list)) this.replaceWithServer(list)
      } catch (e) {
        // 静默，本地保留
      }
    },
    /** 让服务端与本地一致（再来一单等整体替换场景）：清空后合并上传 */
    replaceServerWithLocal() {
      if (!isLogin()) return
      serverCartClear()
        .catch(() => {})
        .then(() => {
          const items = this.items.filter((it) => !it.unmatched && (it.dishId || it.setmealId)).map((it) => payloadOf(it))
          if (!items.length) return
          return serverCartSync(items).then((list) => this.adoptServerIds(list))
        })
        .catch(() => {})
    },

    // ---------- 本地增删（登录态写穿透到服务端，fire-and-forget） ----------
    /** item: {kind:'dish'|'setmeal', dishId?, setmealId?, name, image, price, flavor?, number?} */
    add(item) {
      const id = item.kind === 'setmeal' ? item.setmealId : item.dishId
      const key = this.keyOf(item.kind, id, item.flavor)
      const exist = this.items.find((it) => it.key === key)
      const num = item.number || 1
      let target = exist
      if (exist) {
        exist.number += num
      } else {
        target = {
          key,
          kind: item.kind,
          dishId: item.kind === 'dish' ? item.dishId : undefined,
          setmealId: item.kind === 'setmeal' ? item.setmealId : undefined,
          name: item.name,
          image: item.image,
          price: Number(item.price),
          flavor: item.flavor || '',
          number: num,
        }
        this.items.push(target)
      }
      this.persist()
      if (isLogin() && id) fire(serverCartAdd(payloadOf(target, num)).then((list) => this.adoptServerIds(list)))
    },
    plus(key) {
      const it = this.items.find((x) => x.key === key)
      if (it) {
        it.number++
        this.persist()
        if (isLogin() && (it.dishId || it.setmealId)) fire(serverCartAdd(payloadOf(it, 1)).then((list) => this.adoptServerIds(list)))
      }
    },
    minus(key) {
      const it = this.items.find((x) => x.key === key)
      if (!it) return
      it.number--
      if (it.number <= 0) this.items = this.items.filter((x) => x.key !== key)
      this.persist()
      if (isLogin() && (it.dishId || it.setmealId)) fire(serverCartAdd(payloadOf(it, -1)))
    },
    remove(key) {
      const it = this.items.find((x) => x.key === key)
      this.items = this.items.filter((x) => x.key !== key)
      this.persist()
      if (it && isLogin()) {
        if (it.serverId) fire(serverCartRemove(it.serverId))
        else if (it.dishId || it.setmealId) fire(serverCartAdd(payloadOf(it, -it.number)))
      }
    },
    clear() {
      this.items = []
      this.persist()
      if (isLogin()) fire(serverCartClear())
    },
    setMode(orderType, tableId, tableNo) {
      this.orderType = orderType
      this.tableId = tableId ?? null
      this.tableNo = tableNo ?? ''
      this.persist()
    },
    /** 再来一单：details 来自 OrderVO.details（含 dishId / setmealId），
     *  直接用真实 id 构建购物车项；极少数缺 id 的项标记 unmatched，进入点餐页后由 reconcile() 按名称回填 */
    reorder(details) {
      const items = []
      ;(details || []).forEach((d) => {
        const kind = d.setmealId ? 'setmeal' : 'dish'
        const id = d.setmealId || d.dishId
        const flavor = d.flavor || ''
        const number = Number(d.number) || 1
        if (id) {
          const key = this.keyOf(kind, id, flavor)
          const exist = items.find((it) => it.key === key)
          if (exist) { exist.number += number; return }
          items.push({
            key,
            kind,
            dishId: kind === 'dish' ? String(id) : undefined,
            setmealId: kind === 'setmeal' ? String(id) : undefined,
            name: d.name,
            image: d.image,
            price: Number(d.unitPrice),
            flavor,
            number,
          })
        } else {
          items.push({
            key: this.keyOf('dish', d.name, flavor),
            kind: 'dish',
            dishId: undefined,
            setmealId: undefined,
            name: d.name,
            image: d.image,
            price: Number(d.unitPrice),
            flavor,
            number,
            unmatched: true,
          })
        }
      })
      this.items = items
      this.persist()
      this.replaceServerWithLocal()
    },
    /** 点餐页加载菜单后调用：为缺 id 的项按名称回填真实 id，找不到则剔除 */
    reconcile(categories) {
      if (!this.items.some((it) => it.unmatched)) return
      const all = []
      ;(categories || []).forEach((c) => (c.items || []).forEach((i) => all.push(i)))
      const resolved = []
      this.items.forEach((it) => {
        if (!it.unmatched) { resolved.push(it); return }
        const m = all.find((x) => x.name === it.name)
        if (m) {
          resolved.push({
            key: this.keyOf(m.kind, m.id, it.flavor),
            kind: m.kind,
            dishId: m.kind === 'dish' ? m.id : undefined,
            setmealId: m.kind === 'setmeal' ? m.id : undefined,
            name: m.name,
            image: m.image,
            price: Number(m.price),
            flavor: it.flavor || '',
            number: it.number,
          })
        }
      })
      this.items = resolved
      this.persist()
      this.replaceServerWithLocal()
    },
  },
})
