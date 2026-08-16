import { defineStore } from 'pinia'

const STORAGE_KEY = 'eatnow_cart'

function loadSaved() {
  return uni.getStorageSync(STORAGE_KEY) || {}
}

export const useCartStore = defineStore('cart', {
  state: () => {
    const saved = loadSaved()
    return {
      items: saved.items || [], // [{key, kind, dishId|setmealId, name, image, price, flavor, number}]
      orderType: saved.orderType || 2, // 1堂食 2外卖 3自取
      tableId: saved.tableId || null,
      tableNo: saved.tableNo || '',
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
      })
    },
    keyOf(kind, id, flavor) {
      return `${kind}_${id}|${flavor || ''}`
    },
    /** item: {kind:'dish'|'setmeal', dishId?, setmealId?, name, image, price, flavor?, number?} */
    add(item) {
      const id = item.kind === 'setmeal' ? item.setmealId : item.dishId
      const key = this.keyOf(item.kind, id, item.flavor)
      const exist = this.items.find((it) => it.key === key)
      const num = item.number || 1
      if (exist) {
        exist.number += num
      } else {
        this.items.push({
          key,
          kind: item.kind,
          dishId: item.kind === 'dish' ? item.dishId : undefined,
          setmealId: item.kind === 'setmeal' ? item.setmealId : undefined,
          name: item.name,
          image: item.image,
          price: Number(item.price),
          flavor: item.flavor || '',
          number: num,
        })
      }
      this.persist()
    },
    plus(key) {
      const it = this.items.find((x) => x.key === key)
      if (it) { it.number++; this.persist() }
    },
    minus(key) {
      const it = this.items.find((x) => x.key === key)
      if (!it) return
      it.number--
      if (it.number <= 0) this.items = this.items.filter((x) => x.key !== key)
      this.persist()
    },
    remove(key) {
      this.items = this.items.filter((x) => x.key !== key)
      this.persist()
    },
    clear() {
      this.items = []
      this.persist()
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
    },
  },
})
