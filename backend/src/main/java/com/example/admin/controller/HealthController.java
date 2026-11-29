package com.example.admin.controller;

import com.example.admin.common.R;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 【文件职责】健康检查接口，GET /api/health，返回固定字符串 "ok"
 * 【在架构中的位置】controller 层；它不依赖任何 Service，所以是整个后端最"轻"的一个接口
 * 【初学者先看这里】健康检查用于部署探活和排查"后端到底起没起"，不需要登录。
 *                前端页面报错时先访问这个地址：能返回 ok 说明后端活着，
 *                连不上就说明是后端没启动或端口不通，而不是前端代码写错了
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * 返回健康状态
     *
     * 【为什么这里没有 @RequiresPermission】
     *   没登录的人也要能访问，否则"后端挂了没"这件事就没人能第一时间确认了；
     *   登录拦截器那边同样需要把 /api/health 放进放行名单。
     */
    @GetMapping("/health")
    public R<String> health() {
        return R.ok("ok");
    }
}
