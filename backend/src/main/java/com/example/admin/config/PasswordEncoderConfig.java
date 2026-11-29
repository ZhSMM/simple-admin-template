package com.example.admin.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * 【文件职责】提供密码加密器（BCryptPasswordEncoder）这个 Bean
 * 【在架构中的位置】config 层，Spring 启动时创建，Service 和 DataInitializer 注入使用
 * 【初学者先看这里】为什么不直接 new 一个？
 *   因为"整个应用共用一个加密器实例"更好管理（BCrypt 内部有随机盐的处理逻辑），
 *   注册成 Bean 后，谁需要谁注入，不用到处 new。
 *
 * 【为什么用 BCrypt 而不是 MD5/SHA1】
 *   - MD5/SHA1 是**快**哈希：爆破一张彩虹表几秒就能还原原始密码
 *   - BCrypt 是**慢**哈希：故意设计得很慢（每次哈希几十毫秒），
 *     暴力破解的成本被放大上亿倍
 *   - BCrypt 自带随机盐：同一个密码每次加密结果都不同，
 *     所以数据库里存的哈希不能反推出密码，也没法用 SQL 直接比对
 *
 * ⚠️ 注意：这里只用到了 spring-security-crypto 这个**工具包**，
 *    并没有引入整个 Spring Security 框架，避免初学者被大量配置类劝退。
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * 创建 BCrypt 密码加密器
     *
     * 【默认强度 10 是什么意思】
     *   内部会跑 2^10 = 1024 轮计算。强度越高越安全，但也越慢。
     *   10 是安全性与性能的平衡点，生产环境按业务场景调整。
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
