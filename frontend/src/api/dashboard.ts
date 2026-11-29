/**
 * 【文件职责】
 * 仪表盘统计接口（对应后端 /api/dashboard/stats）。
 *
 * 【在架构中的位置】
 * 被 views/dashboard/index.vue 调用。
 *
 * 【初学者先看这里】
 * 仪表盘只展示 4 个数字，所以后端写了一个"统计专用接口"，
 * 一次请求返回所有计数，而不是前端分别去查 4 个列表接口再算 .length。
 */

import http from './request'
import type { DashboardStats } from './types'

/**
 * 查询统计数据
 * @returns 形如 { userCount: 3, roleCount: 3, menuCount: 20, productCount: 3 }
 */
export function fetchDashboardStats() {
  return http.get<DashboardStats>('/dashboard/stats')
}
