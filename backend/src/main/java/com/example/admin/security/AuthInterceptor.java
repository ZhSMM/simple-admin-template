package com.example.admin.security;

import com.example.admin.common.BusinessException;
import com.example.admin.common.R;
import com.example.admin.config.UserContext;
import com.example.admin.service.SysUserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 【文件职责】在每个请求进入 Controller 之前，校验登录状态并解析出当前用户
 * 【在架构中的位置】security 层，注册在 WebMvcConfig 里，作用于所有 /api/** 请求
 * 【初学者先看这里】拦截器（Interceptor）的工作方式：
 *   1. 前端发来请求
 *   2. **先**执行 preHandle()，返回 true 才继续往下走（进 Controller）
 *   3. Controller 执行完，再执行 afterCompletion()
 *   4. preHandle 返回 false = 请求在这里就被拦下，Controller 根本不会执行
 *
 * 【一次请求在这里发生了什么】
 *   取 Authorization 头 → 解析 Token 拿到 userId → 查数据库拿到这个人的角色和权限
 *   → 放进 UserContext → 放行
 *
 * 【为什么每次请求都查数据库，而不是把权限塞进 Token】
 *   权限会变：管理员刚给用户加了"删除商品"权限，如果权限缓存在 Token 里，
 *   用户得重新登录才能看到新权限。每次查库多花一点点时间，换来"权限立刻生效"。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);

    private final JwtUtil jwtUtil;

    private final SysUserService sysUserService;

    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, SysUserService sysUserService, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.sysUserService = sysUserService;
        this.objectMapper = objectMapper;
    }

    /**
     * 请求进入 Controller 之前执行
     *
     * @return true 放行；false 拦下请求（此时必须自己写回响应）
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        // 1. 浏览器的跨域"预检请求"不带 Token，直接放行，否则前端会报 CORS 错误
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 2. 从请求头里取出 Token
        String token = resolveToken(request);
        if (token == null) {
            writeUnauthorized(response, "请先登录");
            return false;
        }

        // 3. 解析 Token，拿到用户 id
        Long userId;
        try {
            userId = jwtUtil.parseUserId(token);
        } catch (BusinessException e) {
            // 令牌过期或非法
            writeUnauthorized(response, e.getMessage());
            return false;
        }

        // 4. 查数据库：这个用户还存在吗？被停用了吗？有哪些角色和权限？
        LoginUser loginUser = sysUserService.loadLoginUser(userId);
        if (loginUser == null) {
            writeUnauthorized(response, "登录用户不存在或已被停用");
            return false;
        }

        // 5. 存进 ThreadLocal，后面的 Service / 切面随时能取
        UserContext.set(loginUser);
        return true;
    }

    /**
     * 请求处理完毕（无论成功还是抛异常）后执行
     *
     * 【这一步千万别漏】
     *   线程会被归还线程池给下一个请求复用。不清理的话，
     *   下一个请求可能读到上一个用户的身份 —— 越权漏洞。
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    /**
     * 从请求中取出 Token
     *
     * 【为什么兼容两种传法】
     *   ① 标准做法：请求头 Authorization: Bearer xxx（前后端交互都用这个）
     *   ② 兼容做法：?token=xxx —— 用于 <img src="...token=xxx"> 这类浏览器标签页直接发起的请求
     */
    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            header = header.substring("Bearer ".length());
        }
        if (header == null || header.isBlank()) {
            header = request.getParameter("token");
        }
        if (header == null || header.isBlank()) {
            return null;
        }
        return header.trim();
    }

    /**
     * 写回 401 响应
     *
     * 【为什么 HTTP 状态码还是 200】
     *   前端的 axios 响应拦截器是按 **响应体里的 code 字段**判断成功失败的，
     *   不是按 HTTP 状态码。如果这里返回 HTTP 401，浏览器控制台会报错、
     *   而且某些 axios 配置下会直接抛出网络错误，统一的错误处理就失效了。
     *   所以保持 HTTP 200 + body 里 code=401，让前端拦截器统一处理。
     *
     * 【为什么用 ObjectMapper 写 JSON】
     *   提示语里可能有引号等特殊字符，手工拼字符串容易拼出非法 JSON。
     *   交给 ObjectMapper 序列化最稳妥。
     */
    private void writeUnauthorized(HttpServletResponse response, String msg) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(401, msg)));
    }
}
