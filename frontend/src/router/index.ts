/**
 * 【文件职责】
 * 路由表：把"网址"和"页面组件"对应起来，并声明每条路由需要什么权限。
 *
 * 【在架构中的位置】
 * main.ts 里 app.use(router) 之后，整个前端才有"多页面"的能力。
 * 路由守卫（router/guard.ts）在每次跳转前检查登录状态和权限。
 *
 * 【初学者先看这里】
 * - createWebHistory()：用"HTML5 History 模式"，地址栏里没有 # 号，
 *   形如 http://localhost:5173/system/user。刷新页面时服务器要能把任意路径都返回
 *   index.html（Vite 开发服务器已经帮你做好了）。
 * - component: () => import('...')：懒加载。
 *   写成箭头函数 + import()，表示"等用户真要打开这个页面时才去下载这个 JS 文件"，
 *   首屏就会更快。（写法上少了 .vue 后缀里的具体路径要对。）
 * - meta：给路由附加的"备注信息"。我们用它存标题、图标、权限码，
 *   路由守卫和侧边栏菜单都靠它工作。
 *
 * 【⭐ 为什么用"静态路由 + meta.perm"，而不是完全后端动态路由？】
 * 动态路由（登录后向后端要菜单、动态 addRoute）的优点是"加菜单不用改前端"，
 * 但代价是：
 *   1. 页面组件还是要用 import() 的映射表写在代码里，后端只能给路径、给不了组件；
 *   2. 刷新页面时要等菜单接口返回才能动态注册路由，白屏一下，还容易出跳转时序 bug；
 *   3. 对初学者来说，路由在代码里可见可查，好调试。
 * 所以本项目走"静态路由表 + meta.perm 声明权限"这条更直白的路：
 *   - 路由在代码里一目了然；
 *   - 菜单项依然按权限过滤（没权限的菜单不显示、路由也进不去）；
 *   - 后端 sys_menu 表负责"存哪条权限码"，两边用权限码对齐。
 */

import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { setupRouterGuard } from './guard'

/**
 * 给路由的 meta 加上类型声明。
 * 写了这段以后，代码里 to.meta.perm 就是 string | undefined，
 * 而不是未知的 any，编辑器也能提示你属性名有没有写错。
 */
declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题：用于浏览器标签页、面包屑 */
    title?: string
    /** 访问该页面需要的权限码；不写表示"谁都能进" */
    perm?: string
    /** Element Plus 图标组件名，例如 'User' */
    icon?: string
  }
}

/**
 * 路由表
 */
const routes: RouteRecordRaw[] = [
  {
    // 登录页。注意它不在主布局里面 —— 登录时还没有"侧边栏 + 顶栏"可言
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录' }
  },
  {
    // 主布局：左侧菜单 + 顶栏 + 内容区。
    // 它是一个"壳"，真正的页面都在 children 里，通过 <router-view /> 渲染到内容区。
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        // 仪表盘：所有登录用户都能看，所以不写 perm
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '仪表盘', icon: 'Odometer' }
      },
      {
        path: 'system/user',
        name: 'SystemUser',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', icon: 'User', perm: 'system:user:list' }
      },
      {
        path: 'system/role',
        name: 'SystemRole',
        component: () => import('@/views/system/role/index.vue'),
        meta: { title: '角色管理', icon: 'UserFilled', perm: 'system:role:list' }
      },
      {
        path: 'system/menu',
        name: 'SystemMenu',
        component: () => import('@/views/system/menu/index.vue'),
        meta: { title: '菜单管理', icon: 'Menu', perm: 'system:menu:list' }
      },
      {
        // ⭐ 商品管理 = 整个项目的"功能模板"，新增业务模块时照抄它
        path: 'demo/product',
        name: 'DemoProduct',
        component: () => import('@/views/demo/product/index.vue'),
        meta: { title: '商品管理', icon: 'Goods', perm: 'demo:product:list' }
      }
    ]
  },
  {
    // 403：无权限。故意不写 perm，否则没权限的人连 403 页面都进不去
    path: '/403',
    name: 'Forbidden',
    component: () => import('@/views/error/403.vue'),
    meta: { title: '无权限' }
  },
  {
    // 404：页面不存在
    path: '/404',
    name: 'NotFound',
    component: () => import('@/views/error/404.vue'),
    meta: { title: '页面不存在' }
  },
  {
    // 兜底：任何没在路由表里写过的地址，都重定向到 404
    path: '/:pathMatch(.*)*',
    redirect: '/404'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

/**
 * 注册全局前置守卫。
 * 放在这里调用（而不是 main.ts）是为了保证"守卫在第一次导航之前就装好了"，
 * 否则用户刷新页面时可能先闪一下未保护的页面。
 */
setupRouterGuard(router)

export default router
