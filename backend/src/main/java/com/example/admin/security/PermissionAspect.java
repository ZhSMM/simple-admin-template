package com.example.admin.security;

import com.example.admin.common.BusinessException;
import com.example.admin.config.UserContext;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

/**
 * 【文件职责】校验当前用户有没有权限调用被 @RequiresPermission 标注的方法
 * 【在架构中的位置】security 层，切面（Aspect），在 Controller 方法执行**之前**插入校验逻辑
 * 【初学者先看这里】切面是什么？
 *   把"每个方法都要做一遍"的公共逻辑抽出来，用一个注解标在方法上，框架自动帮你执行。
 *   这样 Controller 里只写业务相关的代码，不用每个方法都写一遍"检查权限"的样板代码。
 *
 * 【拦截 vs 切面】
 *   拦截器（AuthInterceptor）：按 URL 拦，本项目用来做"登录校验"
 *   切面（PermissionAspect）：按注解拦，本项目用来做"权限校验"
 *
 * 【重要提醒】
 *   前端隐藏按钮只是**体验优化**（让人别去点没用的按钮），
 *   后端这个校验才是**真正的安全边界**（点不到但能绕过前端直接调接口的人，在这里被挡住）。
 *   两边都要有，缺一不可。
 */
@Aspect
@Component
public class PermissionAspect {

    /**
     * 方法执行前的权限校验
     *
     * 【@Before("@annotation(requiresPermission)") 怎么读】
     *   "@annotation(requiresPermission)" 是一个切点表达式，意思是：
     *   "所有带 @RequiresPermission 注解的方法"。
     *   框架会把注解本身作为参数传进来，于是我们就能知道这个方法要什么权限码。
     *
     * @param requiresPermission 方法上的权限注解
     */
    @Before("@annotation(requiresPermission)")
    public void checkPermission(RequiresPermission requiresPermission) {
        // 1. 拿到当前登录用户（AuthInterceptor 已经放进 UserContext 了）
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            // 走到这里说明拦截器没生效或是配置漏了，属于"没登录"
            throw new BusinessException(401, "请先登录");
        }

        // 2. 超级管理员直接放行
        //    【为什么可以特判】管理员拥有系统全部权限，而系统里的权限点会不断新增，
        //    如果在数据库里给管理员逐条勾选，每加一个功能就要补一次，
        //    迟早会漏掉某个权限，导致管理员自己操作被拦。所以用角色编码直接放行。
        if (loginUser.getRoles() != null && loginUser.getRoles().contains("admin")) {
            return;
        }

        // 3. 普通用户：必须在权限集合里包含这个权限码
        String required = requiresPermission.value();
        if (loginUser.getPermissions() == null || !loginUser.getPermissions().contains(required)) {
            throw new BusinessException(403, "无权限执行该操作");
        }
    }
}
