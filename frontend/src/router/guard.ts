/**
 * 【文件职责】
 * 路由全局前置守卫：每次跳转之前，先检查"有没有登录""有没有权限"。
 *
 * 【在架构中的位置】
 * 被 router/index.ts 调用（setupRouterGuard(router)）。
 *
 * 【初学者先看这里】
 * 什么是"路由守卫"？
 * 路由守卫就是"进门之前先查证件"。beforeEach 里的代码在每次跳转前都会执行，
 * 返回值决定这次跳转能不能继续：
 *   - return true       → 放行，继续跳转
 *   - return '/login'   → 改道去登录页
 *   - return '/403'     → 改道去无权限页
 *
 * 为什么要放在守卫里，而不是在每个页面里写 if 判断？
 * 因为守卫是"统一入口"，不管用户是从地址栏直接输入网址、点菜单、还是点按钮跳转，
 * 都会被检查一遍。写在页面里的话，直接敲网址就能绕过检查。
 *
 * 【⚠️ 安全提醒】
 * 前端守卫只是"体验优化"，真正的权限校验在后端：
 * 即使前端放行了，后端每个接口还有 @RequiresPermission 注解，
 * 没有权限一样会被拒绝。前端守卫的作用是"别让用户看到点了会报错的按钮/页面"。
 */

import type { Router } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getToken } from '@/utils/token'

/**
 * 注册全局前置守卫
 * @param router 路由实例
 */
export function setupRouterGuard(router: Router): void {
  router.beforeEach(async (to) => {
    // useUserStore() 必须在 Pinia 安装之后调用（main.ts 里已经 app.use(pinia)），
    // 否则会报错 "getActivePinia()... no active Pinia"。
    const store = useUserStore()

    // ⓪ 状态自愈：localStorage 才是 Token 的"唯一真相来源"
    //   【为什么要做这一步】
    //     接口返回 401 时，响应拦截器（api/request.ts）会先把 localStorage 里的
    //     Token 删掉，再跳登录页。但那一刻 Pinia 里的 store.token 还是旧值。
    //     如果守卫直接看 store.token，就会认为"用户还登录着"，
    //     把这次跳转改道回首页 —— 表现就是"点了退出登录，页面却不跳转"。
    //     这里以 localStorage 为准把过期的内存状态清掉，状态就不会打架。
    if (!getToken() && store.token) {
      store.resetState()
    }

    // ① 登录页特殊处理：已经登录了就别再进登录页（直接回首页）
    if (to.path === '/login') {
      return store.token ? '/' : true
    }

    // ② 没有 Token = 没登录，一律送回登录页
    //    注意用 query 记住"本来想去哪"，登录后可以跳回去，体验更好
    if (!store.token) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }

    // ③ 有 Token，但权限数组是空的 → 说明是"刷新页面后第一次进来"，
    //    内存里的权限丢了，必须去后端重新拉一次。
    if (store.permissions.length === 0) {
      try {
        await store.fetchUserInfo()
      } catch {
        // 拉取失败（后端没启动 / Token 已失效）→ 回登录页重新登录
        store.clearLoginState()
        return '/login'
      }
    }

    // ④ 权限校验：路由上声明了 meta.perm，就必须拥有对应权限码
    //    （admin 超级管理员在 store.hasPerm 里会被直接放行）
    const required = to.meta.perm
    if (required && !store.hasPerm(required)) {
      return '/403'
    }

    // true = 放行
    return true
  })

  // ⑤ 页面标题统一在"导航完成之后"设置
  //   【为什么放在 afterEach 而不是 beforeEach】
  //     beforeEach 里有一堆 return（改道、跳转 403），每条 return 都会跳过后面的代码，
  //     标题就经常更新不到（比如登出后地址变成了 /login，标题却还停在"商品管理"）。
  //     afterEach 无论最终停在哪个页面都会执行，标题永远不会错。
  router.afterEach((to) => {
    const title = to.meta.title
    document.title = title ? `${title} - 简单后台管理系统` : '简单后台管理系统'
  })
}
