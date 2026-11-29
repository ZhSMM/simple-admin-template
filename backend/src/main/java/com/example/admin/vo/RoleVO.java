package com.example.admin.vo;

import java.util.List;

/**
 * 【文件职责】返回给前端的角色信息
 * 【在架构中的位置】vo 层。service 层查库拿到 SysRole 实体，再补充这个角色拥有的菜单 id，
 *               最后组装成 RoleVO 返回给前端。
 * 【初学者先看这里】VO 的字段不是数据库字段的复制粘贴，而是"前端页面需要什么就给什么"。
 *               比如数据库里没有"这个角色勾了哪些菜单"这一列，
 *               它需要 service 层去 sys_role_menu 关联表查出来再填进 menuIds。
 */
public class RoleVO {

    /** 角色 id */
    private Long id;

    /** 角色名称，给人看，例如"超级管理员" */
    private String roleName;

    /** 角色编码，给程序看，例如 admin */
    private String roleCode;

    /** 状态：1 = 正常，0 = 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间，形如 2026-01-01 10:00:00 */
    private String createTime;

    /**
     * 该角色拥有的菜单 id 列表，例如 [1, 10, 100]。
     * 【它用来干什么】前端"分配权限"弹窗里要回显已勾选的菜单树，
     * 拿到这个列表就能把对应的节点打上勾。
     */
    private List<Long> menuIds;

    // ==================== 下面手写 getter / setter ====================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public List<Long> getMenuIds() {
        return menuIds;
    }

    public void setMenuIds(List<Long> menuIds) {
        this.menuIds = menuIds;
    }
}
