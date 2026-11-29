/**
 * 【文件职责】
 * 认证相关接口：登录、退出、获取当前登录用户信息。
 *
 * 【在架构中的位置】
 * 被 stores/user.ts 调用；页面通常不直接调用它。
 *
 * 【初学者先看这里】
 * 三个接口返回的数据结构完全一样（见 docs/API接口文档.md 第 3.1 节）：
 *   { token, userInfo, roles, permissions }
 * 所以它们共用 api/types.ts 里的 AuthInfo 类型。
 */

import http from './request'
import type { AuthInfo, LoginForm } from './types'

/**
 * 登录
 * @param form 用户名 + 密码
 * @returns token（令牌）、userInfo（用户信息）、roles（角色）、permissions（权限码）
 */
export function login(form: LoginForm) {
  // 地址只写 /auth/login，/api 前缀由 request.ts 的 baseURL 统一补上。
  return http.post<AuthInfo>('/auth/login', form)
}

/**
 * 退出登录
 * 后端是无状态 JWT，退出主要靠前端清掉本地 Token；
 * 这个接口留着是为了"将来后端要做 Token 黑名单时不用改前端"。
 */
export function logout() {
  return http.post<null>('/auth/logout')
}

/**
 * 获取当前登录用户信息（刷新页面后用它恢复用户信息和权限）
 */
export function getUserInfo() {
  return http.get<AuthInfo>('/auth/me')
}
