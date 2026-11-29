package com.example.admin.dto;

/**
 * 【文件职责】新增 / 修改菜单（目录 / 菜单 / 按钮）时接收的参数
 * 【在架构中的位置】dto 层。controller 层读出来交给 service 层保存到 sys_menu 表。
 * 【初学者先看这里】菜单是树形结构，parentId 指向"我挂在谁下面"，
 *               顶级菜单 parentId 传 0。菜单保存好后，service 层通常还会
 *               根据 id 和 parentId 把所有菜单组装成一棵树返回给前端。
 */
public class MenuSaveRequest {

    /**
     * 上级菜单 id，顶级菜单传 0。
     * 【为什么用 0 而不是 null】0 是一个绝不会撞上真实 id 的普通值，
     * 判断"是不是顶级菜单"直接写 parentId == 0，不用额外处理 null。
     */
    private Long parentId;

    /** 菜单名称，例如"用户管理" */
    private String menuName;

    /**
     * 菜单类型：M = 目录、C = 菜单、F = 按钮。
     * 【为什么用 String 而不是枚举】前端传的就是字符串，
     * 用 String 接收最省事；等类型固定下来、需要在后端多处判断时再改成枚举也不迟。
     */
    private String menuType;

    /** 前端路由地址，例如 /system/user；目录和按钮一般为空 */
    private String path;

    /** Element Plus 图标名，例如 User；目录和按钮一般为空 */
    private String icon;

    /** 权限码，例如 system:user:add；目录一般为空 */
    private String perms;

    /** 排序号，数字小的排在前面 */
    private Integer sort;

    /** 状态：1 = 显示，0 = 隐藏 */
    private Integer status;

    // ==================== 下面手写 getter / setter ====================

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
}
