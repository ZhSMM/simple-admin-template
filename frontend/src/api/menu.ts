/**
 * 【文件职责】
 * 菜单管理接口（对应后端 /api/system/menus）。
 *
 * 【在架构中的位置】
 * 被 views/system/menu/index.vue 调用。
 *
 * 【初学者先看这里】
 * 菜单接口不分页 —— 菜单数据量小，而且要展示成树形，
 * 所以后端直接返回一棵完整的树（MenuNode[]）。
 */

import http from './request'
import type { MenuForm, SysMenu } from './types'

/**
 * 查询菜单树列表
 * @returns 树形数组：目录 → 菜单 → 按钮
 */
export function fetchMenuList() {
  return http.get<SysMenu[]>('/system/menus')
}

/**
 * 查询菜单详情
 * @param id 菜单 id
 */
export function fetchMenuDetail(id: number) {
  return http.get<SysMenu>(`/system/menus/${id}`)
}

/**
 * 新增菜单
 * @param data 菜单表单数据
 */
export function createMenu(data: MenuForm) {
  return http.post<SysMenu>('/system/menus', data)
}

/**
 * 修改菜单
 * @param id 菜单 id
 * @param data 菜单表单数据
 */
export function updateMenu(id: number, data: MenuForm) {
  return http.put<SysMenu>(`/system/menus/${id}`, data)
}

/**
 * 删除菜单（有子菜单时后端不允许删除）
 * @param id 菜单 id
 */
export function deleteMenu(id: number) {
  return http.delete<null>(`/system/menus/${id}`)
}

/**
 * 查询全部权限码
 * @returns 形如 ['system:user:list', 'system:user:add', ...]
 */
export function fetchAllPermissions() {
  return http.get<string[]>('/system/menus/permissions')
}
