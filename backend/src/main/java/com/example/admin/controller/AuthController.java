package com.example.admin.controller;

import com.example.admin.common.R;
import com.example.admin.config.UserContext;
import com.example.admin.dto.LoginRequest;
import com.example.admin.dto.LoginResponse;
import com.example.admin.security.LoginUser;
import com.example.admin.service.AuthService;
import com.example.admin.service.SysUserService;
import com.example.admin.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【文件职责】认证接口：登录、退出登录、查询当前登录用户信息，对应前端「登录页」和「刷新页面后恢复用户信息」
 * 【在架构中的位置】controller 层，路径前缀 /api/auth；是唯一一组「不需要权限码」的接口（登录必须先放行，才谈得上别的）
 * 【初学者先看这里】本类故意没有使用 @RequiresPermission —— 权限切面只管带注解的方法；
 *                登录接口如果也要求权限，就变成"必须先登录才能登录"的死循环了
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** 认证业务层，负责校验用户名密码、签发 Token */
    private final AuthService authService;

    /** 用户业务层；/me 接口要用它把当前用户重新查一遍 */
    private final SysUserService sysUserService;

    /** 手写构造器注入：本项目不用 Lombok，所以没有 @RequiredArgsConstructor */
    public AuthController(AuthService authService, SysUserService sysUserService) {
        this.authService = authService;
        this.sysUserService = sysUserService;
    }

    /**
     * 登录：拿用户名密码换 Token
     *
     * 【为什么这里不加 @Valid 之外的其它校验】
     *   用户名密码为空、密码太短这些，由 @Valid 按 LoginRequest 里的注解自动拦住，
     *   校验失败会被全局异常处理器翻译成 code=400，前端直接弹提示。
     */
    @PostMapping("/login")
    public R<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(authService.login(request));
    }

    /**
     * 退出登录：什么都不用做
     *
     * 【为什么服务端什么都不做】
     *   本项目用的是 JWT（无状态令牌）：Token 签发出去之后，服务端不保存任何会话，
     *   所以"注销"这个动作在服务端没有可删除的东西。真正要做的是前端把 localStorage 里的 Token 删掉，
     *   删掉之后前端就不会再带这个 Token，后端自然也就认不出这个用户了。
     */
    @PostMapping("/logout")
    public R<Void> logout() {
        return R.ok();
    }

    /**
     * 查询当前登录用户信息（前端刷新页面后用它恢复用户信息和权限）
     *
     * 【为什么不能直接把登录时的结果存前端】
     *   刷新页面后前端内存里的东西全没了，所以必须重新向后端要一次。
     * 【为什么 token 要从请求头里"取回来"而不是置空】
     *   前端拿到这个接口的响应后会顺手把 token 存回本地，省得刷新一次就要求用户重新登录。
     */
    @GetMapping("/me")
    public R<LoginResponse> me(HttpServletRequest request) {
        // UserContext 里放的是拦截器解析 Token 后存下来的当前登录用户
        LoginUser currentUser = UserContext.get();
        if (currentUser == null) {
            // 正常情况下拦截器已经拦住了未登录的请求，这里只是兜底，避免空指针
            return R.fail(401, "未登录或登录已过期");
        }

        // 重新查一次权限：管理员刚改过权限时，用户不用重新登录就能拿到最新权限
        LoginUser loginUser = sysUserService.loadLoginUser(currentUser.getId());
        if (loginUser == null) {
            return R.fail(404, "用户不存在");
        }

        // 用户详情（含邮箱、状态等展示字段）走查询接口拿，和列表页显示的数据保持一致
        UserVO userInfo = sysUserService.getById(currentUser.getId());

        // 把四块内容重新拼成一个和登录接口结构完全一样的对象
        LoginResponse response = new LoginResponse();
        response.setToken(extractToken(request));
        response.setUserInfo(userInfo);
        response.setRoles(loginUser.getRoles());
        response.setPermissions(loginUser.getPermissions());
        return R.ok(response);
    }

    /**
     * 从请求头里把原始 Token 取出来
     *
     * 【为什么请求头里能拿到 Token】
     *   前端 axios 的请求拦截器会给每个请求加上 Authorization: Bearer <token>，
     *   这里原样解析回去即可（"Bearer " 是固定前缀，一共 7 个字符）。
     */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || header.isBlank()) {
            return null;
        }
        if (header.startsWith("Bearer ")) {
            return header.substring(7).trim();
        }
        return header.trim();
    }
}
