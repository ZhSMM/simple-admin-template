package com.example.admin.config;

import com.example.admin.security.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 【文件职责】注册拦截器、配置跨域
 * 【在架构中的位置】config 层，Spring Boot 自动配置 WebMvc 相关的所有 Bean 时会读取它
 * 【初学者先看这里】Spring Boot 的"自动配置"帮我们省了大量 XML/Java 配置：
 *   只要实现 WebMvcConfigurer 这个接口并加上 @Configuration，
 *   Spring 启动时就会调用你写的方法，把你的配置"合并"进默认配置里。
 *
 * 【跨域是什么】
 *   浏览器有个同源策略：网页只能请求和自己同协议、同域名、同端口的地址。
 *   前端跑在 5173，后端跑在 8080，端口不同 → 属于跨域 → 浏览器会拦截。
 *   解决办法有两种：
 *     ① 开发时用 Vite 代理（前端 vite.config.ts 里已经配好）—— 推荐，最省事
 *     ② 后端加 CORS 响应头（就是下面的 addCorsMappings）—— 生产环境前后端分离部署时用
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    public WebMvcConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    /**
     * 注册登录校验拦截器
     *
     * 【拦截范围】所有 /api/** 的请求
     * 【放行的路径】
     *   /api/auth/login —— 登录接口本身当然不能要求先登录
     *   /api/health    —— 健康检查，用于探活和排查"后端到底起没起"
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/login", "/api/health");
    }

    /**
     * 配置跨域规则
     *
     * 【allowedOriginPatterns("*") 为什么用 Patterns 而不是 OriginPatterns]
     *   allowedOrigins("*") 不允许配合 allowCredentials(true)（浏览器规范），
     *   所以要写成 allowedOriginPatterns("*")，它允许"任意来源 + 带 Cookie"。
     *
     * 【生产环境要收紧】
     *   这里的 "*" 是为了教学方便。上线时请改成具体域名，例如
     *   .allowedOriginPatterns("https://your-domain.com")
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
