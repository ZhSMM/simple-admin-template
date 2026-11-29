package com.example.admin.controller;

import com.example.admin.common.R;
import com.example.admin.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 【文件职责】仪表盘统计接口，对应前端首页「仪表盘」页面的几个统计卡片
 * 【在架构中的位置】controller 层，路径前缀 /api/dashboard；
 *                它只输出"几个数字"，所以返回值直接用 Map（键是卡片名，值是数字）
 * 【初学者先看这里】本类故意不加 @RequiresPermission：仪表盘是登录后的默认首页，
 *                所有登录用户都应该能看到（编辑、访客账号也能看）
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    /** 注入业务层。手写构造器是因为本项目不用 Lombok */
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /**
     * 查询统计数据（用户数、角色数、菜单数、商品数）
     *
     * 【为什么用 Map<String, Object> 而不是写一个 StatsVO 类】
     *   统计项以后可能会增减，用 Map 就不用改 Java 类；
     *   代价是前端要靠约定来取值（比如 stats.userCount）。
     *   如果统计项固定下来了，更好的做法是补一个 DashboardStatsVO。
     */
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(dashboardService.stats());
    }
}
