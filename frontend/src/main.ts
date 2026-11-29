/**
 * 【文件职责】
 * 应用入口：创建 Vue 应用，装上 Pinia / Router / Element Plus，最后挂载到页面上。
 *
 * 【在架构中的位置】
 * 整个前端最先执行的代码就是这里（index.html 里的 <script type="module" src="/src/main.ts">）。
 *
 * 【初学者先看这里】
 * createApp(App) 创建一个"应用实例"。
 * app.use(xxx) 是"安装插件"：Vue 的插件机制，可以把一堆功能（状态管理、路由、UI 库）
 * 一次性装进应用里。
 * app.mount('#app') 把应用挂到 index.html 里的 <div id="app"></div> 上，
 * 从这一刻起，Vue 开始接管这个 div 里的所有渲染。
 *
 * 【安装顺序为什么重要】
 * - 先装 Pinia：路由守卫里要用 useUserStore()，必须在 Pinia 就绪之后；
 * - 再装 Router：装上以后浏览器地址变化就会触发路由渲染；
 * - Element Plus 放在 Router 之后也没关系，它只是注册 UI 组件。
 */

import { createApp, type Component } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 样式：Element Plus 的官方主题样式 + 我们的全局样式
// 顺序有讲究 —— 先引入 Element Plus，我们的 index.scss 写在后面才能覆盖它的默认样式
import 'element-plus/dist/index.css'
import '@/styles/index.scss'

import App from './App.vue'
import router from './router'
import { permDirective } from './directives/permission'

const app = createApp(App)

// ① 状态管理：Pinia（必须在 Router 之前，守卫里要用到 store）
app.use(createPinia())

// ② 路由：注册后地址栏变化就会渲染对应页面
app.use(router)

// ③ UI 组件库：Element Plus，并设置中文语言包
//    locale: zhCn 会把分页器、日期选择器等组件的默认文案换成中文
app.use(ElementPlus, { locale: zhCn })

// ④ 全局注册 Element Plus 的所有图标
//    注册之后模板里可以直接写 <el-icon><User /></el-icon>，不用每个页面都 import
const iconMap = ElementPlusIconsVue as unknown as Record<string, Component>
Object.entries(iconMap).forEach(([name, component]) => {
  app.component(name, component)
})

// ⑤ 全局注册权限指令 v-perm
app.directive('perm', permDirective)

// ⑥ 挂载
app.mount('#app')
