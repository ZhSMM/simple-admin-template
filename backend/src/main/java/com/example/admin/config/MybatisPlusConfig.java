package com.example.admin.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 【文件职责】配置 MyBatis-Plus 的分页插件
 * 【在架构中的位置】config 层，在应用启动时被 Spring 读取，把插件注册进 MyBatis
 * 【初学者先看这里】MyBatis-Plus 的分页不是自动的，必须手动"装"一个插件，
 *   装上之后你调 mapper.selectPage(page, wrapper) 才会自动拼 limit 语句。
 *
 * 【不加插件会怎样】
 *   selectPage 会把**全部**数据查出来再在内存里截取。
 *   表里有 10 万条数据时，页面直接卡死 —— 这就是著名的"分页变全表查询"事故。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 拦截器
     *
     * 【为什么用 DbType.MYSQL】
     *   分页插件要按数据库方言生成 SQL（MySQL 是 `limit ?,?`，SQL Server 是 `offset ? rows fetch next`）。
     *   本项目默认用 H2 并开启 MODE=MySQL，生成的 SQL 与 MySQL 完全一致，
     *   所以统一按 MySQL 方言生成即可，切到真正的 MySQL 时也不用改。
     *
     * @return 交给 Spring 容器管理的拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        // 单页最多查 500 条：防止有人传 pageSize=999999 把数据库拖垮
        pagination.setMaxLimit(500L);
        // 超出最大页后返回空数据，而不是回到第一页（避免死循环）
        pagination.setOverflow(false);

        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
