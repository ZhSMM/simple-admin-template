/**
 * 【文件职责】
 * 角色管理接口（对应后端 /api/system/roles）。
 *
 * 【在架构中的位置】
 * 被 views/system/role/index.vue 调用。
 *
 * 【初学者先看这里】
 * 角色比用户多两个和"权限"相关的接口：
 *   GET /system/roles/menu-tree       拿到整棵菜单树（授权弹窗里的 el-tree 用）
 *   GET /system/roles/{id}/menus       拿到该角色已经勾选的菜单 id（用于回显）
 */

import http from './request'
import type { PageResult, RoleForm, RoleQuery, SysMenu, SysRole } from './types'

/**
 * 分页查询角色
 * @param params 查询条件：页码、每页条数、角色名称、状态
 */
export function fetchRoleList(params: RoleQuery) {
  return http.get<PageResult<SysRole>>('/system/roles', { params })
}

/**
 * 查询角色详情
 * @param id 角色 id
 */
export function fetchRoleDetail(id: number) {
  return http.get<SysRole>(`/system/roles/${id}`)
}

/**
 * 新增角色
 * @param data 角色表单数据
 */
export function createRole(data: RoleForm) {
  return http.post<SysRole>('/system/roles', data)
}

/**
 * 修改角色
 * @param id 角色 id
 * @param data 角色表单数据
 */
export function updateRole(id: number, data: RoleForm) {
  return http.put<SysRole>(`/system/roles/${id}`, data)
}

/**
 * 删除角色（内置 admin 角色不允许删除，角色下有用户时也不允许删除）
 * @param id 角色 id
 */
export function deleteRole(id: number) {
  return http.delete<null>(`/system/roles/${id}`)
}

/**
 * 查询某个角色已经勾选的菜单 id 数组（授权弹窗回显用）
 * @param id 角色 id
 */
export function fetchRoleMenus(id: number) {
  return http.get<number[]>(`/system/roles/${id}/menus`)
}

/**
 * 查询全部菜单树（授权弹窗里的 el-tree 用）
 * @returns 树形数组，根节点是目录，下面是菜单，最里面是按钮
 */
export function fetchMenuTree() {
  return http.get<SysMenu[]>('/system/roles/menu-tree')
}
