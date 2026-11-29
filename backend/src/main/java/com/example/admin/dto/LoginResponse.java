package com.example.admin.dto;

import com.example.admin.vo.UserVO;

import java.util.Set;

/**
 * 【文件职责】登录接口的响应数据：token + 用户信息 + 角色 + 权限码
 * 【在架构中的位置】dto 层。它跟其他 dto 相反——它是"往外送"的：
 *               service 层查完数据填进这个对象，controller 层直接返回给前端。
 * 【初学者先看这里】前端拿到登录成功的结果后要做两件事：
 *               1) 把 token 存进 localStorage，之后每个请求都带上它；
 *               2) 用 roles / permissions 决定页面上显示哪些菜单、哪些按钮。
 */
public class LoginResponse {

    /**
     * 登录令牌（JWT）。
     * 【它是什么】一串"用户信息 + 过期时间 + 签名"拼起来的字符串。
     * 【为什么不用 Session】JWT 是无状态的：服务器不存登录状态，
     * 每次请求靠解析 Token 就能知道是谁，多台服务器部署时不用共享会话。
     * 【注意】前端要用它时必须写成请求头 "Authorization: Bearer xxx"。
     */
    private String token;

    /**
     * 当前登录用户的详细信息（不含密码）。
     * 【为什么用 UserVO 而不是直接返回 SysUser 实体】实体里有 password 字段，
     * 直接返回会把密码哈希泄露给前端；VO 是"专门定义给前端看的形状"，可控又安全。
     */
    private UserVO userInfo;

    /**
     * 当前用户拥有的角色编码集合，例如 ["admin"]。
     * 【为什么用 Set 而不是 List】Set 是不重复的集合，能天然避免同一个角色被查出来两次。
     */
    private Set<String> roles;

    /**
     * 当前用户拥有的所有权限码集合，例如 ["system:user:list", "demo:product:add"]。
     * 【和 roles 的关系】roles 是"你是谁"，permissions 是"你能干什么"，
     * 前端判断按钮显不显示用的是 permissions，不是 roles。
     */
    private Set<String> permissions;

    // ==================== 下面手写 getter / setter ====================

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserVO getUserInfo() {
        return userInfo;
    }

    public void setUserInfo(UserVO userInfo) {
        this.userInfo = userInfo;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public void setRoles(Set<String> roles) {
        this.roles = roles;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(Set<String> permissions) {
        this.permissions = permissions;
    }
}
