package com.example.admin.dto;

import java.util.List;

/**
 * 【文件职责】新增 / 修改用户时接收的参数
 * 【在架构中的位置】dto 层。controller 层用 @RequestBody 把它从 JSON 请求体里读出来，
 *               再交给 service 层做真正的处理（查重、加密密码、保存角色关联）。
 * 【初学者先看这里】同一个类同时用于"新增"和"修改"两个接口，
 *               靠调用方来判断字段：password 传空字符串表示"这次不改密码"。
 */
public class UserSaveRequest {

    /** 登录账号。创建时必填；修改时一般不传（账号不允许改） */
    private String username;

    /**
     * 登录密码（明文）。
     * 【重要】这个字段收的是明文，service 层必须用 BCrypt 加密后再存进数据库。
     * 【为什么这里没有 @NotBlank】因为修改用户时前端会传空字符串表示"不改密码"，
     * 如果加 @NotBlank，修改操作会被校验拦下来。
     */
    private String password;

    /** 昵称，页面上显示给人看的名字 */
    private String nickname;

    /** 邮箱 */
    private String email;

    /** 状态：1 = 正常，0 = 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /**
     * 要分配的角色 id 列表，例如 [1, 2] 表示给这个用户"超级管理员"和"编辑"两个角色。
     * 【为什么用 List 而不是 String 的逗号分隔串】前端传 JSON 数组最自然，
     * 后端拿到就是 List，不用再 split 拆字符串、也不用处理空串这种脏输入。
     */
    private List<Long> roleIds;

    // ==================== 下面手写 getter / setter ====================

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }
}
