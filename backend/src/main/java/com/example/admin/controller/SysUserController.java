package com.example.admin.controller;

import com.example.admin.common.PageResult;
import com.example.admin.common.R;
import com.example.admin.dto.UserSaveRequest;
import com.example.admin.security.RequiresPermission;
import com.example.admin.service.SysUserService;
import com.example.admin.vo.RoleVO;
import com.example.admin.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 【文件职责】用户管理接口，对应前端「系统管理 → 用户管理」页面
 * 【在架构中的位置】controller 层，是 HTTP 请求进入后端的第一站；只负责
 *                接参数 → 调 Service → 装进统一响应体，不写业务规则
 * 【初学者先看这里】@RestController = 返回值直接写进响应体（JSON）；
 *                @RequestMapping 是这一组接口的公共前缀；
 *                每个方法上的 @RequiresPermission 才是"没有权限就调不通"的真正开关
 */
@RestController
@RequestMapping("/api/system/users")
public class SysUserController {

    /** 注入业务层。手写构造器是因为本项目不用 Lombok */
    private final SysUserService sysUserService;

    public SysUserController(SysUserService sysUserService) {
        this.sysUserService = sysUserService;
    }

    /**
     * 分页查询用户
     *
     * 【为什么参数用 @RequestParam 而不是对象】
     *   分页和查询条件都是零散参数，用注解直接接最直观；
     *   将来参数变多了，可以再换成 Query 对象，Spring 会自动封装。
     */
    @GetMapping
    @RequiresPermission("system:user:list")
    public R<PageResult<UserVO>> page(
            @RequestParam(name = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(name = "username", required = false) String username,
            @RequestParam(name = "nickname", required = false) String nickname,
            @RequestParam(name = "status", required = false) Integer status) {
        return R.ok(sysUserService.page(pageNum, pageSize, username, nickname, status));
    }

    /**
     * 查询用户详情
     *
     * 【为什么详情也要加权限码】
     *   权限码是"接口级"的，不是"页面级"的。能看到列表不代表能看详情，
     *   两个接口都写上 system:user:list，规则才一致。
     */
    @GetMapping("/{id}")
    @RequiresPermission("system:user:list")
    public R<UserVO> getById(@PathVariable("id") Long id) {
        return R.ok(sysUserService.getById(id));
    }

    /**
     * 新增用户
     *
     * 【为什么用 @Valid @RequestBody】
     *   @RequestBody 把前端发来的 JSON 转成 UserSaveRequest 对象；
     *   @Valid 再按对象字段上的注解（用户名不能为空、密码至少 6 位等）逐条校验，
     *   不合格就直接返回 400，请求根本进不到 Service。
     */
    @PostMapping
    @RequiresPermission("system:user:add")
    public R<Void> create(@Valid @RequestBody UserSaveRequest request) {
        sysUserService.create(request);
        return R.ok();
    }

    /**
     * 修改用户
     *
     * 【为什么路径上的 id 和请求体里的字段要分成两处】
     *   id 决定"改哪一条"，请求体决定"改成什么样"；
     *   分开写可以避免前端在请求体里偷偷传一个别的 id。
     */
    @PutMapping("/{id}")
    @RequiresPermission("system:user:edit")
    public R<Void> update(@PathVariable("id") Long id, @Valid @RequestBody UserSaveRequest request) {
        sysUserService.update(id, request);
        return R.ok();
    }

    /**
     * 删除用户（单个）
     *
     * 【为什么返回 R<Void> 而不是 R<UserVO】
     *   删除没有"返回值"可给前端看，只需要告诉前端"成功/失败"，
     *   所以用 Void 表示"这次调用没有业务数据"。
     */
    @DeleteMapping("/{id}")
    @RequiresPermission("system:user:remove")
    public R<Void> delete(@PathVariable("id") Long id) {
        sysUserService.delete(id);
        return R.ok();
    }

    /**
     * 批量删除用户
     *
     * 【为什么放在 /{id} 前面声明】
     *   字面量路径 "/batch" 比 "/{id}" 更具体，先声明可以避免路由歧义，
     *   读代码的人一眼也能看出这是"两个路径"。
     * 【前端怎么传】
     *   DELETE /api/system/users/batch?ids=1,2,3 —— Spring 会把逗号分隔的字符串
     *   自动拆成 List<Long>，这就是 @RequestParam List<Long> 的能力。
     */
    @DeleteMapping("/batch")
    @RequiresPermission("system:user:remove")
    public R<Void> batchDelete(@RequestParam(name = "ids") List<Long> ids) {
        sysUserService.batchDelete(ids);
        return R.ok();
    }

    /**
     * 角色下拉选项：给"新增/编辑用户"弹窗里的角色多选框用
     *
     * 【为什么这个接口也要放在 /{id} 前面】
     *   同上："/role-options" 是固定文字，如果被 "/{id}" 抢先匹配，
     *   Spring 会把 "role-options" 当成 id 去查数据库，结果就是查不到。
     */
    @GetMapping("/role-options")
    @RequiresPermission("system:user:list")
    public R<List<RoleVO>> roleOptions() {
        return R.ok(sysUserService.roleOptions());
    }
}
