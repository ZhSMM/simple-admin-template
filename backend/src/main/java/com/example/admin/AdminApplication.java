package com.example.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 【文件职责】后端程序的启动入口
 * 【在架构中的位置】整个后端只有这一个 main 方法，它负责把整个 Spring 容器"拉起来"
 * 【初学者先看这里】两个注解就够了：
 *   ① @SpringBootApplication = 告诉 Spring「以本类所在包为根，扫描并管理所有组件」
 *      （组件 = @Controller / @Service / @Component / @Mapper 这类被 Spring 托管的类）
 *   ② @MapperScan = 告诉 MyBatis「去哪个包找 Mapper 接口」
 *
 * 【启动后发生了什么】
 *   1. Spring 扫描 com.example.admin 下所有类，把 Service、Controller 等注册进容器
 *   2. 自动配置数据源：按 application.yml 的配置创建 H2（或 MySQL）连接
 *   3. 执行 db/schema.sql 建表
 *   4. 执行 DataInitializer 灌入初始账号和菜单权限
 *   5. 启动内嵌 Tomcat，监听 8080 端口
 */
@SpringBootApplication
@MapperScan("com.example.admin.mapper")
public class AdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(AdminApplication.class, args);
    }
}
