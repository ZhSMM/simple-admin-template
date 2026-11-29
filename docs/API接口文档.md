# 接口契约文档（前后端共同约定）

> ⚠️ 这份文档是**前后端共同的唯一约定**。改接口前先改这里，再改代码。
> 阅读顺序建议：先看「1. 统一响应体」，再看「2. 认证流程」，最后按需查「3. 接口清单」。

---

## 1. 统一响应体

后端**所有**接口都返回下面这个结构（成功与失败都一样），前端只认这一种格式。

```jsonc
{
  "code": 200,        // 业务状态码：200 成功；400 参数错误；401 未登录/令牌失效；403 无权限；404 资源不存在；500 服务器异常
  "msg": "success",   // 提示文案，前端可直接用 ElMessage 弹给用户看
  "data": { }         // 业务数据，可以是对象、数组、null
}
```

**分页接口的 data 结构**（固定这四个字段）：

```jsonc
{
  "records": [ ],     // 当前页的数据数组
  "total": 100,      // 总条数
  "current": 1,      // 当前页码
  "size": 10,        // 每页条数
  "pages": 10        // 总页数
}
```

### 后端对应的 Java 类型

```java
// 统一响应体
public class R<T> {
    private Integer code;
    private String  msg;
    private T       data;
    // 静态工厂：R.ok(data) / R.ok() / R.fail(code, msg)
}

// 分页结果
public class PageResult<T> {
    private List<T> records;
    private Long   total;
    private Long   current;
    private Long   size;
    private Long   pages;
}
```

### 错误码表

| code | 含义 | 典型场景 | 前端处理 |
|------|------|----------|----------|
| 200 | 成功 | — | 正常渲染数据 |
| 400 | 参数错误 | 必填没填、密码太短、用户名重复 | 弹 `msg` 提示，不跳转 |
| 401 | 未登录 / Token 失效 | 没带 Token、Token 过期、Token 非法 | 清除本地 Token，跳转登录页 |
| 403 | 无权限 | 没有该接口的权限码 | 弹 `msg` 提示 |
| 404 | 资源不存在 | 查/改/删一个不存在的 id | 弹 `msg` 提示 |
| 500 | 服务器异常 | 未捕获的异常 | 弹「系统繁忙」，后端打印堆栈 |

---

## 2. 认证与权限流程

### 2.1 Token 怎么用

1. 前端调用 `POST /api/auth/login` 成功后，把返回的 `token` 存进 `localStorage`。
2. 之后每个请求都在请求头带上：

```
Authorization: Bearer <token>
```

3. 后端的 `AuthInterceptor` 拦截所有 `/api/**` 请求（放行登录接口），
   解析 Token → 取出用户 id → 放进 `UserContext`（ThreadLocal）。
4. Token 过期或非法 → 后端返回 `code=401` → 前端响应拦截器清 Token 并跳登录页。

> **为什么用 ThreadLocal？**
> Tomcat 用一个线程处理一个请求，`ThreadLocal` 让「当前登录用户」只在这个线程内可见，
> 请求处理完线程归还线程池时会被清理，不会串号。

### 2.2 权限码（perms）从哪来

```
用户 sys_user ──(sys_user_role)──▶ 角色 sys_role ──(sys_role_menu)──▶ 菜单/权限点 sys_menu
                                          │
                                          └──▶ 该角色拥有的所有 perms 汇总成字符串数组
```

- 登录成功时，后端查出这个用户的**所有权限码**，一起返回给前端。
- 前端用两种方式使用权限码：
  - **菜单级**：`router` 的 `meta.perm` —— 没权限就不显示这个菜单项、也不允许访问该路由。
  - **按钮级**：`v-perm="'system:user:add'"` 指令 —— 没权限就隐藏这个按钮。
- 后端用 `@RequiresPermission("system:user:add")` 注解 —— **前端隐藏只是好看，后端才是真正的防线**。

### 2.3 权限码命名规范

`模块:对象:动作`，全小写冒号分隔。

| 模块 | 对象 | 动作 | 完整权限码示例 |
|------|------|------|----------------|
| system | user | list/add/edit/remove | `system:user:add` |
| system | role | list/add/edit/remove/assign | `system:role:assign` |
| system | menu | list/add/edit/remove | `system:menu:list` |
| demo | product | list/add/edit/remove | `demo:product:add` |

### 2.4 超级管理员

`role_code = admin` 的角色是超级管理员，**拥有全部权限**，后端在校验时直接放行。

---

## 3. 接口清单

所有接口以 `/api` 开头。参数中 `pageNum` 默认 1，`pageSize` 默认 10。

### 3.1 认证模块 `/api/auth`

#### POST `/api/auth/login` 登录

请求体：

```json
{ "username": "admin", "password": "123456" }
```

响应 `data`：

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9....",
  "userInfo": { "id": 1, "username": "admin", "nickname": "超级管理员", "email": "admin@example.com", "status": 1 },
  "roles": ["admin"],
  "permissions": ["system:user:list", "system:user:add", "demo:product:list"]
}
```

> `permissions` 里已包含"目录/菜单"对应的权限码，也包含按钮级权限码。

#### POST `/api/auth/logout` 退出登录

请求体：无。响应 `data`：`null`。
（后端是无状态 JWT，退出主要是让前端清 Token。）

#### GET `/api/auth/me` 获取当前登录用户信息

请求体：无。响应 `data`：与登录接口的 `data` **完全同构**。
（前端刷新页面后用它恢复用户信息与权限。）

---

### 3.2 用户管理 `/api/system/users`

权限码：`system:user:list` / `system:user:add` / `system:user:edit` / `system:user:remove`

#### GET `/api/system/users` 分页查询用户

Query 参数：

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| pageNum | number | 否 | 页码，默认 1 |
| pageSize | number | 否 | 每页条数，默认 10 |
| username | string | 否 | 用户名，模糊匹配 |
| nickname | string | 否 | 昵称，模糊匹配 |
| status | number | 否 | 状态：1 正常 0 停用 |

响应 `data`：`PageResult<SysUserVO>`

```jsonc
{
  "records": [
    { "id": 1, "username": "admin", "nickname": "超级管理员", "email": "admin@example.com",
      "status": 1, "remark": "内置账号", "createTime": "2026-01-01 10:00:00",
      "roleIds": [1], "roleNames": ["超级管理员"] }
  ],
  "total": 3, "current": 1, "size": 10, "pages": 1
}
```

#### GET `/api/system/users/{id}` 用户详情

响应 `data`：`SysUserVO`（同列表项）。

#### POST `/api/system/users` 新增用户

请求体：

```json
{ "username": "zhangsan", "password": "123456", "nickname": "张三",
  "email": "zhangsan@example.com", "status": 1, "remark": "测试账号", "roleIds": [2] }
```

`username` 唯一；`password` 最少 6 位；`roleIds` 可为空。

#### PUT `/api/system/users/{id}` 修改用户

请求体：

```json
{ "nickname": "张三丰", "email": "zs@example.com", "status": 1,
  "remark": "", "roleIds": [2, 3], "password": "" }
```

- `password` 传空字符串表示**不改密码**；传非空值才重置密码。
- **不允许修改自己的 `status` 为停用**，也不允许删除自己（后端拦截）。

#### DELETE `/api/system/users/{id}` 删除用户

响应 `data`：`null`。逻辑删除（数据库里 `deleted` 置 1）。

#### DELETE `/api/system/users/batch?ids=1,2` 批量删除用户

Query：`ids` 为逗号分隔的 id 列表。响应 `data`：`null`。

#### GET `/api/system/users/role-options` 角色下拉选项

请求体：无。响应 `data`：

```json
[ { "id": 1, "roleName": "超级管理员", "roleCode": "admin" } ]
```

> 注意：这个接口给"新增/编辑用户"弹窗里的角色多选框用，
> **必须放在 `/api/system/users/{id}` 之前注册路由**，否则 `/{id}` 会把 `role-options` 当成 id。

---

### 3.3 角色管理 `/api/system/roles`

权限码：`system:role:list` / `system:role:add` / `system:role:edit` / `system:role:remove` / `system:role:assign`

#### GET `/api/system/roles` 分页查询角色

Query：`pageNum`、`pageSize`、`roleName`（模糊）、`status`。
响应 `data`：`PageResult<SysRoleVO>`

```jsonc
{
  "records": [
    { "id": 1, "roleName": "超级管理员", "roleCode": "admin", "status": 1,
      "remark": "拥有全部权限", "createTime": "2026-01-01 10:00:00", "menuIds": [1,2,3] }
  ],
  "total": 3, "current": 1, "size": 10, "pages": 1
}
```

#### GET `/api/system/roles/{id}` 角色详情 → `SysRoleVO`

#### POST `/api/system/roles` 新增角色

```json
{ "roleName": "运营人员", "roleCode": "operator", "status": 1, "remark": "只读", "menuIds": [1, 10, 11] }
```

#### PUT `/api/system/roles/{id}` 修改角色 → 同上结构

#### DELETE `/api/system/roles/{id}` 删除角色

> 内置角色 `admin` 不允许删除；角色下还有用户时不允许删除。

#### GET `/api/system/roles/{id}/menus` 查询角色已勾选的菜单 id

响应 `data`：`[1, 10, 11]`

#### GET `/api/system/roles/menu-tree` 全部菜单树（授权用）

响应 `data`：`MenuNode[]`

```jsonc
[
  { "id": 1, "parentId": 0, "menuName": "系统管理", "menuType": "M", "path": "/system",
    "icon": "Setting", "perms": null, "sort": 1, "children": [
      { "id": 10, "parentId": 1, "menuName": "用户管理", "menuType": "C", "path": "/system/user",
        "icon": "User", "perms": "system:user:list", "sort": 1, "children": [
          { "id": 100, "parentId": 10, "menuName": "新增用户", "menuType": "F", "path": null,
            "icon": null, "perms": "system:user:add", "sort": 1, "children": [] }
        ] }
    ] }
]
```

> `menuType`：`M` 目录 / `C` 菜单 / `F` 按钮（权限点）。

---

### 3.4 菜单管理 `/api/system/menus`

权限码：`system:menu:list` / `system:menu:add` / `system:menu:edit` / `system:menu:remove`

#### GET `/api/system/menus` 菜单树列表 → `MenuNode[]`（结构同上）

#### GET `/api/system/menus/{id}` 菜单详情 → `MenuNode`

#### POST `/api/system/menus` 新增菜单

```json
{ "parentId": 1, "menuName": "用户管理", "menuType": "C", "path": "/system/user",
  "icon": "User", "perms": "system:user:list", "sort": 1, "status": 1 }
```

#### PUT `/api/system/menus/{id}` 修改菜单 → 同上结构

#### DELETE `/api/system/menus/{id}` 删除菜单

> 有子菜单时不允许删除。

#### GET `/api/system/menus/permissions` 全部权限码列表 → `string[]`

---

### 3.5 功能模板：商品管理 `/api/demo/products`

> ⭐ **这是整个项目的「功能模板」**：新增一个业务模块时，**照抄这一节的 6 个接口
> + 前端对应的 1 个页面**即可。具体步骤见 `docs/04-功能模板.md`。

权限码：`demo:product:list` / `demo:product:add` / `demo:product:edit` / `demo:product:remove`

#### GET `/api/demo/products` 分页查询商品

Query：`pageNum`、`pageSize`、`name`（模糊）、`category`（精确）、`status`（1 正常 0 下架）

响应 `data`：`PageResult<ProductVO>`

```jsonc
{
  "records": [
    { "id": 1, "name": "机械键盘", "category": "外设", "price": 299.00, "stock": 50,
      "status": 1, "remark": "示例数据", "createTime": "2026-01-01 10:00:00", "updateTime": "2026-01-01 10:00:00" }
  ],
  "total": 3, "current": 1, "size": 10, "pages": 1
}
```

#### GET `/api/demo/products/{id}` 商品详情 → `ProductVO`

#### POST `/api/demo/products` 新增商品

```json
{ "name": "人体工学椅", "category": "家具", "price": 899.00, "stock": 20, "status": 1, "remark": "" }
```

#### PUT `/api/demo/products/{id}` 修改商品 → 同上结构

#### DELETE `/api/demo/products/{id}` 删除商品（逻辑删除）

#### DELETE `/api/demo/products/batch?ids=1,2` 批量删除商品

---

### 3.6 仪表盘 `/api/dashboard`

#### GET `/api/dashboard/stats` 统计数据

响应 `data`：

```json
{ "userCount": 3, "roleCount": 3, "menuCount": 20, "productCount": 3 }
```

---

## 4. 数据库表设计

| 表名 | 说明 | 与其他表的关系 |
|------|------|----------------|
| `sys_user` | 用户表 | 多对多 `sys_role` |
| `sys_role` | 角色表 | 多对多 `sys_menu` |
| `sys_menu` | 菜单/权限点表（目录 M / 菜单 C / 按钮 F） | — |
| `sys_user_role` | 用户-角色关联表 | `user_id` + `role_id` |
| `sys_role_menu` | 角色-菜单关联表 | `role_id` + `menu_id` |
| `biz_product` | 商品表（功能模板示例业务表） | — |

建表语句见 `backend/src/main/resources/db/schema.sql`，
初始化数据见 `backend/src/main/resources/db/data.sql`。

---

## 5. 初始账号

| 账号 | 密码 | 角色 | 能看到什么 |
|------|------|------|-----------|
| `admin` | `123456` | 超级管理员 | 全部菜单与按钮 |
| `editor` | `123456` | 编辑 | 商品管理（查看/新增/编辑）、仪表盘 |
| `guest` | `123456` | 访客 | 商品管理（只读）、仪表盘 |

> 三个账号都是**逻辑删除**状态下唯一，重复执行初始化脚本不会重复插入。
