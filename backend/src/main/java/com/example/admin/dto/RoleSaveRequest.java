package com.example.admin.dto;

import java.util.List;

/**
 * 【文件职责】新增 / 修改角色时接收的参数
 * 【在架构中的位置】dto 层。controller 层读出来交给 service 层，
 *               service 层负责保存角色本身，再把 menuIds 写进 sys_role_menu 关联表。
 * 【初学者先看这里】"角色授权"是本项目的核心动作：
 *               保存角色时顺带把选中的菜单 id 列表一起提交，
 *               后端在同一个事务里更新 sys_role_menu 表。
 */
public class RoleSaveRequest {

    /** 角色名称，给人看，例如"运营人员" */
    private String roleName;

    /**
     * 角色编码，给程序看，例如 operator。
     * 【重要】后端判断"是不是超级管理员"用的是这个字段（role_code = 'admin'），
     * 所以改角色名不会影响程序逻辑，但改编码会。
     */
    private String roleCode;

    /** 状态：1 = 正常，0 = 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /**
     * 该角色拥有的菜单 id 列表。
     * 【它和数据库表怎么对应】service 层会先删掉这个角色原有的 sys_role_menu 记录，
     * 再把这里的每个 id 插入一条新记录（这样"取消勾选"也能正确生效）。
     */
    private List<Long> menuIds;

    // ==================== 下面手写 getter / setter ====================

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

    public List<Long> getMenuIds() {
        return menuIds;
    }

    public void setMenuIds(List<Long> menuIds) {
        this.menuIds = menuIds;
    }
}
