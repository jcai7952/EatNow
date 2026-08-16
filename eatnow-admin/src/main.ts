import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { setupGuard } from './router/guard'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import 'element-plus/dist/index.css'
import './styles/index.scss'

const app = createApp(App)

app.use(createPinia())
app.use(router)
setupGuard(router)

// 全局注册图标组件（菜单图标按名称动态渲染需要）
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.mount('#app')
