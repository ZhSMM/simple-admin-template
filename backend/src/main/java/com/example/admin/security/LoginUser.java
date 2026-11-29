package com.example.admin.security;

import java.util.HashSet;
import java.util.Set;

/**
 * 【文件职责】"当前登录用户"的信息载体
 * 【在架构中的位置】security 层，由 AuthInterceptor 查库后填充，放进 UserContext
 * 【初学者先看这里】这个对象只在一次请求的生命周期内有效（存在 ThreadLocal 里）
 *
 * 【为什么 roles 用 Set 而不是 List】
 *   角色和权限码都是"去重集合"语义：一个用户可能通过多个角色拿到同一个权限码。
 *   用 Set 天然去重，判断时也更快（Set.contains 是 O(1)）。
 */
public class LoginUser {

    /** 用户 id */
    private Long id;

    /** 登录账号 */
    private String username;

    /** 昵称，页面右上角显示用 */
    private String nickname;

    /** 角色编码集合，如 {"admin", "editor"} */
    private Set<String> roles = new HashSet<>();

    /** 权限码集合，如 {"system:user:add", "demo:product:list"} */
    private Set<String> permissions = new HashSet<>();

    public LoginUser() {
    }

    public LoginUser(Long id, String username, String nickname) {
        this.id = id;
        this.username = username;
        this.nickname = nickname;
    }

    /** 追加一个角色编码 */
    public void addRole(String roleCode) {
        this.roles.add(roleCode);
    }

    /** 追加一个权限码 */
    public void addPermission(String perm) {
        this.permissions.add(perm);
    }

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
