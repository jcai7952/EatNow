// 桌台选择：小程序端扫码，H5 端手动输入桌号
import { getTableById, getTableByNo } from '@/api/shop'

/** 从扫码结果(如 http://host/#/pages/menu/menu?tableId=3)中解析 tableId */
export function parseTableId(str) {
  const m = /[?&]tableId=(\d+)/.exec(String(str || ''))
  return m ? m[1] : ''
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
          const table = await getTableById(id)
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
