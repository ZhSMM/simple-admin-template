/**
 * 【文件职责】
 * 存放整个项目共用的 TypeScript 类型（接口的"数据形状"）。
 *
 * 【在架构中的位置】
 * api/ 下的每个接口文件都会 import 这里的类型；
 * views/ 下的页面也会 import 这里的类型。
 *
 * 【初学者先看这里】
 * 为什么类型要单独放一个文件？
 * 因为同一个数据会在多个地方出现：
 *   - 用户列表接口返回 SysUser[]
 *   - 用户详情接口返回 SysUser
 *   - 新增用户的表单提交 UserForm
 * 如果每处都手写一遍 { id: number; username: string; ... }，
 * 字段一改就要到处改，还很容易改漏。集中放一处，改一次全局生效。
 *
 * 【命名小约定】
 * - 以 I 开头的是"接口"（interface），本项目统一不加 I 前缀，保持简洁；
 * - xxxQuery = 列表页的查询条件；xxxForm = 新增/编辑表单的数据；
 * - VO（View Object）= 后端返回给前端看的对象，这里直接用不带 VO 后缀的名字。
 */

/* ============================================================
 * 一、通用结构（对应后端 R<T> 和 PageResult<T>）
 * ============================================================ */

/** 后端统一响应体。T 代表 data 里装的是什么类型。 */
export interface ApiResult<T = unknown> {
  /** 业务状态码：200 成功 / 400 参数错误 / 401 未登录 / 403 无权限 / 404 不存在 / 500 异常 */
  code: number
  /** 提示文案，前端可以直接弹给用户看 */
  msg: string
  /** 业务数据 */
  data: T
}

/** 分页结果（对应后端 PageResult<T>），四个字段固定不变。 */
export interface PageResult<T> {
  /** 当前页的数据数组 */
  records: T[]
  /** 总条数 */
  total: number
  /** 当前页码 */
  current: number
  /** 每页条数 */
  size: number
  /** 总页数 */
  pages: number
}

/* ============================================================
 * 二、登录 / 当前用户
 * ============================================================ */

/** 登录表单 */
export interface LoginForm {
  username: string
  password: string
}

/** 当前登录用户的基本信息 */
export interface SysUserInfo {
  id: number
  username: string
  nickname: string
  email: string
  /** 1 正常 / 0 停用 */
  status: number
}

/**
 * 登录接口、/auth/me 接口返回的数据（两个接口结构完全一样）。
 * 权限模型：用户 → 角色 → 菜单/权限点，最终汇总成一串权限码给前端。
 */
export interface AuthInfo {
  /** JWT 令牌 */
  token: string
  /** 当前用户信息 */
  userInfo: SysUserInfo
  /** 角色编码数组，例如 ['admin']、['editor'] */
  roles: string[]
  /** 权限码数组，例如 ['system:user:list', 'demo:product:add'] */
  permissions: string[]
}

/* ============================================================
 * 三、用户管理
 * ============================================================ */

/** 用户列表里的一行 */
export interface SysUser {
  id: number
  username: string
  nickname: string
  email: string
  /** 1 正常 / 0 停用 */
  status: number
  /** 备注 */
  remark: string
  /** 创建时间，字符串格式 '2026-01-01 10:00:00' */
  createTime: string
  /** 拥有的角色 id 数组 */
  roleIds?: number[]
  /** 拥有的角色名称数组（表格里逗号拼接显示） */
  roleNames?: string[]
}

/** 用户列表的查询条件（对应后端的 Query 参数） */
export interface UserQuery {
  pageNum: number
  pageSize: number
  /** 用户名，模糊匹配 */
  username: string
  /** 昵称，模糊匹配 */
  nickname: string
  /** 状态：1 正常 / 0 停用；'' 表示"不限" */
  status: number | ''
}

/** 新增 / 修改用户的表单数据 */
export interface UserForm {
  /** 有 id 就是修改，没有 id 就是新增 */
  id?: number
  /** 用户名（新增时必填，修改时后端忽略） */
  username?: string
  /** 密码：新增必填且至少 6 位；修改时留空字符串表示"不改密码" */
  password?: string
  nickname?: string
  email?: string
  /** 1 正常 / 0 停用 */
  status: number
  remark?: string
  /** 勾选的角色 id 数组 */
  roleIds?: number[]
}

/** 角色下拉选项（用户表单里的角色多选框用） */
export interface RoleOption {
  id: number
  roleName: string
  roleCode: string
}

/* ============================================================
 * 四、角色管理
 * ============================================================ */

/** 角色列表里的一行 */
export interface SysRole {
  id: number
  roleName: string
  roleCode: string
  /** 1 正常 / 0 停用 */
  status: number
  remark: string
  createTime: string
  /** 该角色拥有的菜单 id 数组（可能为空或后端不返回） */
  menuIds?: number[]
}

/** 角色列表的查询条件 */
export interface RoleQuery {
  pageNum: number
  pageSize: number
  /** 角色名称，模糊匹配 */
  roleName: string
  /** 状态：1 正常 / 0 停用；'' 表示"不限" */
  status: number | ''
}

/** 新增 / 修改角色的表单数据 */
export interface RoleForm {
  id?: number
  roleName: string
  roleCode: string
  /** 1 正常 / 0 停用 */
  status: number
  remark?: string
  /** 分配权限时勾选的菜单 id 数组 */
  menuIds?: number[]
}

/* ============================================================
 * 五、菜单管理
 * ============================================================ */

/**
 * 菜单类型：
 * - M = 目录（Directory，只有菜单，没有页面）
 * - C = 菜单（Menu，对应一个前端页面）
 * - F = 按钮（Function，只是一个权限点，没有页面）
 */
export type MenuType = 'M' | 'C' | 'F'

/** 菜单树节点 */
export interface SysMenu {
  id: number
  /** 父菜单 id，0 表示顶级 */
  parentId: number
  menuName: string
  menuType: MenuType
  /** 路由地址；目录和按钮可能是 null */
  path: string | null
  /** Element Plus 图标组件名，例如 'User'、'Setting' */
  icon: string | null
  /** 权限码，例如 'system:user:list'；没有则 null */
  perms: string | null
  /** 排序号，越小越靠前 */
  sort: number
  /** 1 正常 / 0 停用 */
  status?: number
  /** 子菜单数组 */
  children?: SysMenu[]
}

/** 新增 / 修改菜单的表单数据 */
export interface MenuForm {
  id?: number
  /** 上级菜单 id，0 表示顶级 */
  parentId: number
  menuName: string
  menuType: MenuType
  path?: string
  icon?: string
  perms?: string
  sort: number
  /** 1 正常 / 0 停用 */
  status: number
}

/* ============================================================
 * 六、商品管理（功能模板）
 * ============================================================ */

/** 商品列表里的一行 */
export interface Product {
  id: number
  name: string
  category: string
  price: number
  stock: number
  /** 1 上架 / 0 下架 */
  status: number
  remark: string
  createTime: string
  updateTime: string
}

/** 商品列表的查询条件 */
export interface ProductQuery {
  pageNum: number
  pageSize: number
  /** 商品名称，模糊匹配 */
  name: string
  /** 分类，精确匹配 */
  category: string
  /** 状态：1 上架 / 0 下架；'' 表示"不限" */
  status: number | ''
}

/** 新增 / 修改商品的表单数据 */
export interface ProductForm {
  id?: number
  name: string
  category: string
  price: number
  stock: number
  /** 1 上架 / 0 下架 */
  status: number
  remark?: string
}

/* ============================================================
 * 七、仪表盘
 * ============================================================ */

/** 仪表盘统计数据 */
export interface DashboardStats {
  userCount: number
  roleCount: number
  menuCount: number
  productCount: number
}
