package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 【文件职责】菜单 / 权限点表 sys_menu 的实体类：一行菜单记录对应这里的一个 SysMenu 对象
 * 【在架构中的位置】entity 层（数据层的最底下一层），由 mapper 层负责读写数据库。
 * 【初学者先看这里】这张表同时承担两个角色：
 *               1) 目录 / 菜单 —— 用来拼出前端左侧的树形导航；
 *               2) 按钮 —— 没有页面，只提供一串"权限码"字符串（如 system:user:add）。
 *               所以「菜单」和「权限点」共用一张表，授权时用一棵树就能一次勾完。
 */
@TableName("sys_menu")
public class SysMenu {

    /**
     * 主键 id，由数据库自增生成。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 上级菜单 id，顶级菜单填 0。
     * 【为什么用 0 而不是 null 表示顶级】0 是一个肯定存在、且不可能被用到的普通数字，
     * 判断时直接写 parentId == 0，不用额外处理 null，代码更简洁。
     */
    private Long parentId;

    /** 菜单名称，例如"系统管理""用户管理""新增用户" */
    private String menuName;

    /**
     * 菜单类型，只有三种取值：
     *   M = 目录（只做分组，没有页面，出现在侧边栏里可以展开）
     *   C = 菜单（对应一个真正的页面）
     *   F = 按钮（没有页面，只提供一个权限码）
     */
    private String menuType;

    /**
     * 前端路由地址，例如 /system/user。
     * 【注意】目录和按钮类型的 path 一般是空的（按钮没有页面，目录不绑定页面）。
     */
    private String path;

    /** Element Plus 的图标名，例如 User、Setting。目录/按钮一般为空 */
    private String icon;

    /**
     * 权限码，格式固定为「模块:对象:动作」，例如 system:user:add。
     * 【作用】这是前后端约定的"通行证"：
     *   前端用 v-perm="'system:user:add'" 决定按钮要不要显示；
     *   后端用 @RequiresPermission("system:user:add") 决定接口放不放行。
     *   后端才是真正的防线，前端隐藏只是好看。
     */
    private String perms;

    /**
     * 排序号，数字小的排在前面。
     * 【为什么不用插入顺序来排序】维护菜单时经常要调整顺序，
     * 有一个专门的数字字段改起来最方便。
     */
    private Integer sort;

    /**
     * 状态：1 = 显示，0 = 隐藏。
     * 【和别的表的状态含义略有不同】用户/角色是"能不能用"，菜单是"显不显示"。
     */
    private Integer status;

    /** 创建时间，对应数据库的 DATETIME 列 */
    private LocalDateTime createTime;

    /** 更新时间，每次修改记录时由 Service 层刷新 */
    private LocalDateTime updateTime;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么这个类没有 deleted 字段】菜单是配置数据，不需要像用户/角色那样
    //   保留"已删除"的历史痕迹，删掉就是真的删掉这一行（物理删除）。
    //   因此这里也**没有** @TableLogic 注解。

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public String getMenuType() {
        return menuType;
    }

    public void setMenuType(String menuType) {
        this.menuType = menuType;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getPerms() {
        return perms;
    }

    public void setPerms(String perms) {
        this.perms = perms;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
