package com.example.admin.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 【文件职责】声明"这个接口需要什么权限码"
 * 【在架构中的位置】security 层，标在 Controller 的方法上，由 PermissionAspect 读取并校验
 * 【初学者先看这里】它就像一个标签，写在方法上告诉框架"进这个方法前先看看用户有没有 XXX 权限"
 *
 * 【三个注解分别是什么意思】
 *   @Target(ElementType.METHOD) —— 只能标在方法上（不能标在类上，因为一个类里不同方法权限不同）
 *   @Retention(RetentionPolicy.RUNTIME) —— 运行时保留（不保留的话反射读不到，权限校验就失效了）
 *   @Documented —— 让这个注解出现在生成的 JavaDoc 里
 *
 * 【用法】
 *   @RequiresPermission("system:user:add")
 *   public R<Void> create(...) { ... }
 *
 * 【权限码命名规范】模块:对象:动作，例如
 *   system:user:list / system:user:add / system:role:assign / demo:product:remove
 *   命名统一后，才能保证"数据库里的权限码"、"后端注解"、"前端 v-perm"三处对得上。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequiresPermission {

    /**
     * 需要的权限码
     *
     * @return 例如 "system:user:add"
     */
    String value();
}
