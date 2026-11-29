/**
 * 【文件职责】
 * 用户管理接口（对应后端 /api/system/users）。
 *
 * 【在架构中的位置】
 * 被 views/system/user/index.vue 调用。
 *
 * 【初学者先看这里】
 * 这个文件是"CRUD 四件套"的样板：
 *   查列表 fetchXxxList → 查详情 fetchXxxDetail
 *   增 createXxx        → 改 updateXxx
 *   删 deleteXxx        → 批量删 batchDeleteXxxs
 * 商品管理（api/product.ts）的写法和它一模一样，可以直接照抄。
 */

import http from './request'
import type { PageResult, RoleOption, SysUser, UserForm, UserQuery } from './types'

/**
 * 分页查询用户
 * @param params 查询条件：页码、每页条数、用户名、昵称、状态
 */
export function fetchUserList(params: UserQuery) {
  // config.params 会被 axios 拼成 ?pageNum=1&pageSize=10&username=xxx
  return http.get<PageResult<SysUser>>('/system/users', { params })
}

/**
 * 查询用户详情
 * @param id 用户 id
 */
export function fetchUserDetail(id: number) {
  return http.get<SysUser>(`/system/users/${id}`)
}

/**
 * 新增用户
 * @param data 用户表单数据
 */
export function createUser(data: UserForm) {
  return http.post<SysUser>('/system/users', data)
}

/**
 * 修改用户
 * @param id 用户 id
 * @param data 用户表单数据（password 传空串表示不改密码）
 */
export function updateUser(id: number, data: UserForm) {
  return http.put<SysUser>(`/system/users/${id}`, data)
}

/**
 * 删除用户（后端是逻辑删除：数据库里 deleted 置 1）
 * @param id 用户 id
 */
export function deleteUser(id: number) {
  return http.delete<null>(`/system/users/${id}`)
}

/**
 * 批量删除用户
 * @param ids 要删除的用户 id 数组
 */
export function batchDeleteUsers(ids: number[]) {
  // 后端约定：ids 是逗号分隔的字符串，例如 ?ids=1,2,3
  return http.delete<null>('/system/users/batch', { params: { ids: ids.join(',') } })
}

/**
 * 查询角色下拉选项（新增/编辑用户弹窗里的"角色多选框"要用）
 * @returns 形如 [{ id: 1, roleName: '超级管理员', roleCode: 'admin' }]
 */
export function fetchRoleOptions() {
  return http.get<RoleOption[]>('/system/users/role-options')
}
