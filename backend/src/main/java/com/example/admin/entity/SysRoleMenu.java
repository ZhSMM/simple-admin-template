package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 【文件职责】角色-菜单关联表 sys_role_menu 的实体类：一行代表"某个角色拥有某个菜单/权限点"
 * 【在架构中的位置】entity 层（数据层的最底下一层），由 mapper 层负责读写数据库。
 * 【初学者先看这里】这是第二张"桥表"，它把角色和菜单连起来：
 *               用户 →（sys_user_role）→ 角色 →（sys_role_menu）→ 菜单/权限点
 *               两张桥表合起来，实现「用户 → 角色 → 权限」的两跳查询，
 *               这就是 RBAC（基于角色的访问控制）的数据基础。
 *
 * 【⚠️ 给 Service 层同学的重要提醒】
 *   和 SysUserRole 一样，这个类**没有 @TableId**（用组合主键 role_id + menu_id），
 *   所以不要调用 selectById / updateById / deleteById，
 *   要用条件构造器（Wrappers.lambdaQuery()）来查询和删除。
 */
@TableName("sys_role_menu")
public class SysRoleMenu {

    /**
     * 角色 id，对应 sys_role.id。
     */
    private Long roleId;

    /**
     * 菜单 id，对应 sys_menu.id。
     */
    private Long menuId;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok】见 SysUser 类里的说明：本项目刻意让 getter/setter 手写可见。

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public Long getMenuId() {
        return menuId;
    }

    public void setMenuId(Long menuId) {
        this.menuId = menuId;
    }
}
