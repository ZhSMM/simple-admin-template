package com.example.admin.vo;

import java.util.List;

/**
 * 【文件职责】返回给前端的菜单 / 权限点信息（带子菜单的树形结构）
 * 【在架构中的位置】vo 层。service 层先查出所有菜单（一张平表），
 *               再根据 parentId 把它们组装成一棵树，最后返回 List<MenuVO>。
 * 【初学者先看这里】树形结构怎么来的？以最常见的"两层"为例：
 *               所有 parentId = 0 的菜单是根节点，其余菜单按 parentId 挂到对应的父节点下，
 *               一层一层往下拼，最后每层都塞进 children 列表。
 */
public class MenuVO {

    /** 菜单 id */
    private Long id;

    /** 上级菜单 id，顶级菜单为 0 */
    private Long parentId;

    /** 菜单名称，例如"用户管理" */
    private String menuName;

    /** 菜单类型：M = 目录、C = 菜单、F = 按钮 */
    private String menuType;

    /** 前端路由地址，例如 /system/user；目录和按钮一般为空 */
    private String path;

    /** Element Plus 图标名，例如 User */
    private String icon;

    /** 权限码，例如 system:user:add */
    private String perms;

    /** 排序号，数字小的排在前面 */
    private Integer sort;

    /** 状态：1 = 显示，0 = 隐藏 */
    private Integer status;

    /**
     * 子菜单列表。
     * 【为什么这里是自己类型 List<MenuVO>】因为菜单树会一层套一层，
     * 目录下面有菜单、菜单下面有按钮，所以这个字段装的还是 MenuVO，
     * 这样才能无限层级地往下嵌套。
     * 【叶子节点是空列表不是 null】前端遍历时直接 v-for 即可，不用先判空。
     */
    private List<MenuVO> children;

    // ==================== 下面手写 getter / setter ====================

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

    public List<MenuVO> getChildren() {
        return children;
    }

    public void setChildren(List<MenuVO> children) {
        this.children = children;
    }
}
