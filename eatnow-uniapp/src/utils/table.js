// 桌台选择：小程序端扫码，H5 端手动输入桌号
// v2：桌台二维码形如 {qr_base_url}pages/menu/menu?shopId=1&tableId=1，扫码后先切门店再查桌台
import { getTableById, getTableByNo } from '@/api/shop'
import { useCartStore } from '@/store/cart'

/** 从扫码结果(如 http://host/#/pages/menu/menu?shopId=1&tableId=3)中解析 tableId */
export function parseTableId(str) {
  const m = /[?&]tableId=(\d+)/.exec(String(str || ''))
  return m ? m[1] : ''
}

/** 从扫码结果中解析 shopId（无则返回 ''） */
export function parseShopId(str) {
  const m = /[?&]shopId=(\d+)/.exec(String(str || ''))
  return m ? m[1] : ''
}

/** 若扫码结果带 shopId 且与当前门店不同，则先切换门店（清空购物车），并补拉门店名 */
export async function applyScannedShop(str) {
  const shopId = parseShopId(str)
  if (!shopId) return false
  const cart = useCartStore()
  if (String(shopId) === String(cart.shopId)) return false
  cart.setShop({ id: shopId })
  await cart.loadShopInfo()
  return true
}

/**
 * 选择桌台，返回 {id, tableNo, area, seats} 或 null（用户取消 / 失败）
 * - MP-WEIXIN：调起扫码
 * - H5 及其它：弹窗输入桌号
 */
export function pickTable() {
  return new Promise((resolve) => {
    // #ifdef MP-WEIXIN
    uni.scanCode({
      onlyFromCamera: false,
      scanType: ['qrCode'],
      success: async (res) => {
        const id = parseTableId(res.result)
        if (!id) {
          uni.showToast({ title: '无效的桌台二维码', icon: 'none' })
          resolve(null)
          return
        }
        try {
          const switched = await applyScannedShop(res.result)
          const table = await getTableById(id)
          if (switched) {
            const cart = useCartStore()
            uni.showToast({ title: `已切换到 ${cart.shopName || '所扫门店'}`, icon: 'none' })
          }
          resolve(table)
        } catch (e) {
          resolve(null)
        }
      },
      fail: () => resolve(null),
    })
    // #endif
    // #ifndef MP-WEIXIN
    uni.showModal({
      title: '输入桌号',
      editable: true,
      placeholderText: '请输入桌号，如 A01',
      confirmText: '确定',
      confirmColor: '#ff6b35',
      success: async (res) => {
        if (!res.confirm) { resolve(null); return }
        const no = (res.content || '').trim()
        if (!no) {
          uni.showToast({ title: '请输入桌号', icon: 'none' })
          resolve(null)
          return
        }
        try {
          // 允许直接粘贴桌台二维码链接
          const idFromUrl = parseTableId(no)
          if (idFromUrl) {
            await applyScannedShop(no)
            resolve(await getTableById(idFromUrl))
            return
          }
          const table = await getTableByNo(no)
          resolve(table)
        } catch (e) {
          resolve(null)
        }
      },
      fail: () => resolve(null),
    })
    // #endif
  })
}
