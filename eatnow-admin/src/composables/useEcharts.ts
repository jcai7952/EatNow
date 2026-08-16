import { onBeforeUnmount, onMounted, type Ref } from 'vue'
import * as echarts from 'echarts'
import type { EChartsOption, ECharts } from 'echarts'

/**
 * 简易 echarts 封装：onMounted 初始化，窗口 resize 自动响应，卸载时 dispose。
 * 使用：const chart = useEcharts(elRef); chart.setOption({...})
 */
export function useEcharts(el: Ref<HTMLElement | undefined | null>) {
  let instance: ECharts | null = null
  let pending: EChartsOption | null = null

  function ensure(): ECharts | null {
    if (instance) return instance
    if (el.value) {
      instance = echarts.init(el.value)
      if (pending) {
        instance.setOption(pending)
        pending = null
      }
    }
    return instance
  }

  function setOption(option: EChartsOption, notMerge = true) {
    const ins = ensure()
    if (ins) {
      ins.setOption(option, notMerge)
    } else {
      pending = option
    }
  }

  function resize() {
    instance?.resize()
  }

  function showLoading() {
    ensure()?.showLoading({ text: '加载中...', color: '#ff6b35' })
  }

  function hideLoading() {
    instance?.hideLoading()
  }

  onMounted(() => {
    ensure()
    window.addEventListener('resize', resize)
  })

  onBeforeUnmount(() => {
    window.removeEventListener('resize', resize)
    instance?.dispose()
    instance = null
  })

  return { setOption, resize, showLoading, hideLoading, getInstance: () => instance }
}

/** 品牌配色 */
export const CHART_COLORS = ['#ff6b35', '#409eff', '#67c23a', '#e6a23c', '#9b59b6', '#f56c6c', '#1abc9c', '#909399']
