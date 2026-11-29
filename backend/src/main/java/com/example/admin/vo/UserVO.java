package com.example.admin.vo;

import java.util.List;

/**
 * 【文件职责】返回给前端的用户信息
 * 【在架构中的位置】vo 层（视图对象）。它的上一层是 controller 层（把对象转成 JSON 返回），
 *               下面接的是 entity 层（service 层查库拿到实体，再转换成这个 VO）。
 * 【初学者先看这里】vo = View Object（视图对象），
 *               它规定了"前端会收到什么形状的数据"。
 *               为什么不直接把实体 SysUser 返回给前端？
 *               两个原因：一是实体里有 password 字段，返回出去等于泄露密码哈希；
 *               二是实体的 createTime 是 LocalDateTime，序列化格式由框架决定，
 *               前端不好直接显示，而 VO 里我们统一约定成 "2026-01-01 10:00:00" 这样的字符串。
 */
public class UserVO {

    /** 用户 id */
    private Long id;

    /** 登录账号 */
    private String username;

    /** 昵称，页面上显示给人看的名字 */
    private String nickname;

    /** 邮箱 */
    private String email;

    /** 状态：1 = 正常，0 = 停用 */
    private Integer status;

    /** 备注 */
    private String remark;

    /**
     * 创建时间，形如 2026-01-01 10:00:00。
     * 【为什么用 String】前端拿到就能直接丢进表格显示，不用自己处理时区和补零，
     * 也避免了浏览器把 UTC 时间算成北京时间导致"差 8 小时"的问题。
     */
    private String createTime;

    /**
     * 这个用户的角色 id 列表，例如 [1, 2]。
     * 【它用来干什么】前端"编辑用户"弹窗里要回显勾选了哪些角色，
     * 拿到这个列表就能把对应的多选框打上勾。
     */
    private List<Long> roleIds;

    /**
     * 这个用户的角色名，逗号拼接，例如 "超级管理员,编辑"。
     * 【为什么拼成字符串而不是数组】列表页表格里只显示一行文字，
     * 拼好的字符串直接放进单元格里就行，省得前端再循环一次拼装。
     */
    private String roleNames;

    // ==================== 下面手写 getter / setter ====================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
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

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public List<Long> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Long> roleIds) {
        this.roleIds = roleIds;
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
    }
}
