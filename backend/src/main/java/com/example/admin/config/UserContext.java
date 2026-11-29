package com.example.admin.config;

import com.example.admin.security.LoginUser;

/**
 * 【文件职责】保存"当前这个请求是谁登录的"
 * 【在架构中的位置】config 层，被 AuthInterceptor 写入，被 Service / PermissionAspect 读取
 * 【初学者先看这里】为什么要用 ThreadLocal？
 *
 *   Tomcat 用**一个线程处理一个请求**。Service 方法不知道自己是被哪个请求调用的，
 *   但它总需要知道"当前用户是谁"（比如记录操作人、判断能不能删自己）。
 *
 *   ThreadLocal 相当于给**当前线程**开了一个专属小抽屉：
 *   - 这个线程里的任何代码都能放东西进去、拿出来
 *   - 别的线程（别的请求）完全看不到，互不干扰
 *
 * 【为什么必须 clear()】
 *   线程处理完请求后会被归还线程池，给下一个请求复用。
 *   如果不清理，下一个请求可能读到**上一个用户的身份** —— 这是严重的越权漏洞。
 *   所以 AuthInterceptor.afterCompletion() 里一定会调 UserContext.clear()。
 */
public class UserContext {

    /** 当前线程的用户信息容器。static 表示全进程只有一份 ThreadLocal 本身 */
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
        // 工具类，不允许实例化
    }

    /** 写入当前用户（由 AuthInterceptor 调用） */
    public static void set(LoginUser loginUser) {
        HOLDER.set(loginUser);
    }

    /** 读取当前用户；没登录时返回 null */
    public static LoginUser get() {
        return HOLDER.get();
    }

    /** 读取当前用户 id；没登录时返回 null */
    public static Long getUserId() {
        LoginUser loginUser = HOLDER.get();
        return loginUser == null ? null : loginUser.getId();
    }

    /** 清空（请求结束时必须调用） */
    public static void clear() {
        // 用 remove() 而不是 set(null)：remove 还能把这个线程的 ThreadLocalMap 项彻底移除，避免内存泄漏
        HOLDER.remove();
    }
}
