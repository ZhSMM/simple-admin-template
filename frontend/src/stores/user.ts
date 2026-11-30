/**
 * 【文件职责】
 * 全局"用户状态仓库"：保存 Token、当前用户、角色、权限码，并提供登录/退出等动作。
 *
 * 【在架构中的位置】
 * Pinia 是 Vue 官方的全局状态管理库。
 * 这里的 store 被三个地方使用：
 *   1. router/guard.ts  —— 路由守卫里判断"有没有登录""有没有权限"；
 *   2. directives/permission.ts —— v-perm 指令里判断"要不要隐藏这个按钮"；
 *   3. 各页面（layouts/BasicLayout.vue、views/dashboard/index.vue）—— 显示昵称、角色等。
 *
 * 【初学者先看这里】
 * 为什么要用 store？直接用 localStorage 不行吗？
 * 行，但会有两个问题：
 *   1. 组件之间传值麻烦（"当前用户昵称"要传给顶栏、仪表盘……）；
 *   2. "数据变了，界面要跟着变"这件事需要响应式（ref/reactive），
 *      localStorage 本身不是响应式的，改了它界面不会自动更新。
 * Pinia 里的 ref/reactive 就是来解决这个的：改一下 store，页面上所有用到它的地方自动更新。
 *
 * 【为什么用"组合式写法"（setup 风格）】
 * defineStore 的写法有两种：选项式（state/getters/actions 三个大对象）
 * 和组合式式（直接在里面写 ref / function）。
 * 本项目用组合式式，因为它和普通 Vue 组件的写法几乎一模一样，学起来更直观。
 */

import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getUserInfo, login as loginApi, logout as logoutApi } from '@/api/auth'
import { getToken, removeToken, setToken } from '@/utils/token'
import type { AuthInfo, LoginForm, SysUserInfo } from '@/api/types'

export const useUserStore = defineStore('user', () => {
  /**
   * ==================== state（状态）====================
   */

  /** 登录令牌。初始值直接从 localStorage 读 —— 这样刷新页面后 Token 还在，用户不用重新登录。 */
  const token = ref<string>(getToken())

  /** 当前登录用户的基本信息；没登录时是 null */
  const userInfo = ref<SysUserInfo | null>(null)

  /** 当前用户的角色编码数组，例如 ['admin'] */
  const roles = ref<string[]>([])

  /** 当前用户的权限码数组，例如 ['system:user:list', 'demo:product:add'] */
  const permissions = ref<string[]>([])

  /**
   * ==================== getters（派生状态）====================
   * getter = "由别的状态算出来的值"，改了源数据它会自动更新。
   */

  /** 是否已登录（只看有没有 Token） */
  const isLogin = computed(() => token.value.length > 0)

  /** 当前用户的昵称；没登录就显示"未登录"，避免模板里出现 null */
  const nickname = computed(() => userInfo.value?.nickname ?? '未登录')

  /**
   * ==================== actions（动作）====================
   * action = "会做事情的方法"，可以是异步的（发请求）。
   */

  /**
   * 登录
   * @param form 用户名 + 密码
   * @returns 后端返回的完整登录信息（token / userInfo / roles / permissions）
   *
   * 做了什么：
   * 1. 调后端登录接口；
   * 2. Token 存两处 —— Pinia（给界面用）+ localStorage（刷新页面后还在）；
   * 3. 用户信息、角色、权限码存进 store，界面上立刻就能用。
   */
  async function login(form: LoginForm): Promise<AuthInfo> {
    const data = await loginApi(form)

    token.value = data.token
    setToken(data.token)

    userInfo.value = data.userInfo
    roles.value = data.roles ?? []
    permissions.value = data.permissions ?? []

    return data
  }

  /**
   * 拉取当前登录用户信息（刷新页面后用来"恢复权限"）
   *
   * 为什么刷新页面后必须再调一次 /auth/me？
   * 因为 localStorage 里只有 Token，用户信息、角色、权限码都在内存里，
   * 刷新页面内存就被清空了。而路由守卫要靠 permissions 判断"能不能进这个页面"，
   * 所以第一次进入任意页面时必须先把权限拿回来。
   *
   * @returns 后端返回的登录信息
   */
  async function fetchUserInfo(): Promise<AuthInfo> {
    const data = await getUserInfo()

    // /auth/me 的返回结构和登录接口完全一样，所以处理方式也一样
    if (data.token) {
      token.value = data.token
      setToken(data.token)
    }

    userInfo.value = data.userInfo
    roles.value = data.roles ?? []
    permissions.value = data.permissions ?? []

    return data
  }

  /**
   * 退出登录
   *
   * 【执行顺序很重要：先清本地，再通知后端】
   *   假设反过来做（先发请求、等后端返回后再清）：
   *   当后端返回 401（Token 过期、账号被删）时，响应拦截器会**立刻**跳登录页，
   *   而这一刻 store.token 还是旧值 —— 路由守卫会以为"你还登录着"，
   *   把这次跳转改道回首页，于是就出现"点了退出登录，页面却不跳转，只剩状态变了"。
   *
   *   先清本地就没有这个时间差：不管后端返回什么，前端状态都是干净的。
   */
  async function logout(): Promise<void> {
    // ① 先把本地状态彻底清干净（内存 + localStorage）
    //    界面会立刻变成"未登录"，路由守卫也能正确放行到登录页
    //    （注意变量名不能叫 token，否则会把外层的 ref 变量遮蔽掉）
    const cachedToken = token.value
    clearLoginState()

    // ② 再通知后端（这一步是"尽力而为"）
    try {
      // localStorage 已经清空了，但后端仍然需要知道"退出的是谁"，
      // 所以把刚才那个 Token 手动放进请求头传过去
      await logoutApi(cachedToken)
    } catch {
      // 后端没启动 / Token 已经失效都无所谓：本地状态已经清干净了
    }
  }

  /**
   * 清空"内存里"的登录状态（token / 用户信息 / 角色 / 权限码）
   *
   * 【为什么不顺手删 localStorage】
   *   因为退出登录时还要用这个 Token 调一次后端接口，
   *   先删掉就发不出去了。所以拆成两个方法：
   *   - resetState()     只清内存（页面马上变成"未登录"）
   *   - clearLoginState() 内存 + localStorage 一起清（真正登出）
   */
  function resetState(): void {
    token.value = ''
    userInfo.value = null
    roles.value = []
    permissions.value = []
  }

  /**
   * 彻底清空登录状态（内存 + localStorage）
   *
   * 什么时候用：
   *   - 用户主动退出登录
   *   - 接口返回 401，登录态已经失效
   */
  function clearLoginState(): void {
    resetState()
    removeToken()
  }

  /**
   * 判断当前用户是否拥有某个（些）权限码
   *
   * @param code 权限码，或者权限码数组
   * @returns 有权限返回 true
   *
   * 规则：
   * 1. 角色里有 'admin'（超级管理员）→ 一律 true；
   * 2. 传单个权限码 → 判断是否在 permissions 里；
   * 3. 传数组 → "拥有其中任意一个"就返回 true（与后端的 @RequiresPermission 语义一致）。
   */
  function hasPerm(code: string | string[]): boolean {
    // 超级管理员拥有一切权限
    if (roles.value.includes('admin')) {
      return true
    }

    // 把参数统一成数组，后面的逻辑就只需要写一套
    const codes = Array.isArray(code) ? code : [code]

    // 没传任何权限码 → 视为不需要权限
    if (codes.length === 0) {
      return true
    }

    // some 的含义："数组里只要有一个满足条件就返回 true"
    return codes.some((item) => permissions.value.includes(item))
  }

  /**
   * ==================== 导出 ====================
   * setup 写法里 return 出去的，就是这个 store 对外暴露的全部内容。
   * 组件里用 useUserStore() 拿到后，就能访问 store.token / store.userInfo / store.login() 等。
   */
  return {
    // state
    token,
    userInfo,
    roles,
    permissions,
    // getters
    isLogin,
    nickname,
    // actions
    login,
    fetchUserInfo,
    logout,
    resetState,
    clearLoginState,
    hasPerm
  }
})
