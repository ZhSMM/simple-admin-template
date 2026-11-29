package com.example.admin.controller;

import com.example.admin.common.PageResult;
import com.example.admin.common.R;
import com.example.admin.dto.RoleSaveRequest;
import com.example.admin.security.RequiresPermission;
import com.example.admin.service.SysRoleService;
import com.example.admin.vo.MenuVO;
import com.example.admin.vo.RoleVO;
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
 * 【文件职责】角色管理接口，对应前端「系统管理 → 角色管理」页面（含角色授权弹窗）
 * 【在架构中的位置】controller 层，路径前缀 /api/system/roles；
 *                它和 SysMenuController 是"互相配合"的一对：角色管"谁能用"，菜单管"能用哪些"
 * 【初学者先看这里】角色 = 一组权限码的集合。给用户发角色，就等于一次性发一批权限；
 *                菜单树数据来自 SysRoleService，所以角色页面和菜单页面看到的树是同一份
 */
@RestController
@RequestMapping("/api/system/roles")
public class SysRoleController {

    /** 注入业务层。手写构造器是因为本项目不用 Lombok */
    private final SysRoleService sysRoleService;

    public SysRoleController(SysRoleService sysRoleService) {
        this.sysRoleService = sysRoleService;
    }

    /**
     * 分页查询角色
     *
     * 【查询条件为什么只有 roleName 和 status】
     *   角色一般数量不多，前端只提供"按角色名模糊查 + 按状态过滤"两个条件就够了；
     *   需要更多条件时，照着这个方法加一个 @RequestParam 即可。
     */
    @GetMapping
    @RequiresPermission("system:role:list")
    public R<PageResult<RoleVO>> page(
            @RequestParam(name = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(name = "roleName", required = false) String roleName,
            @RequestParam(name = "status", required = false) Integer status) {
        return R.ok(sysRoleService.page(pageNum, pageSize, roleName, status));
    }

    /**
     * 查询角色详情（含该角色已经勾选的菜单 id）
     *
     * 【为什么详情要连菜单 id 一起给】
     *   编辑角色时，前端要把已勾选的菜单回显成勾选状态，
     *   一次请求拿全，省得前端再发一次请求。
     */
    @GetMapping("/{id}")
    @RequiresPermission("system:role:list")
    public R<RoleVO> getById(@PathVariable("id") Long id) {
        return R.ok(sysRoleService.getById(id));
    }

    /**
     * 新增角色
     *
     * 【权限码是 system:role:add 而不是 system:role:list】
     *   "能看"和"能新增"是两件不同的事，权限码分得越细，管理员越能精确控制。
     */
    @PostMapping
    @RequiresPermission("system:role:add")
    public R<Void> create(@Valid @RequestBody RoleSaveRequest request) {
        sysRoleService.create(request);
        return R.ok();
    }

    /**
     * 修改角色（名称、状态、备注，以及重新勾选的菜单）
     *
     * 【为什么角色修改里还能改菜单】
     *   菜单勾选 = 权限分配，所以"改角色"和"分配权限"是同一个保存动作，
     *   前端一个弹窗一次提交，后端 Service 里统一处理。
     */
    @PutMapping("/{id}")
    @RequiresPermission("system:role:edit")
    public R<Void> update(@PathVariable("id") Long id, @Valid @RequestBody RoleSaveRequest request) {
        sysRoleService.update(id, request);
        return R.ok();
    }

    /**
     * 删除角色
     *
     * 【为什么删除前要检查】
     *   内置角色 admin 不能删；角色下面还有用户时也不能删。
     *   这些业务规则写在 Service 里，Controller 只负责把请求转过去。
     */
    @DeleteMapping("/{id}")
    @RequiresPermission("system:role:remove")
    public R<Void> delete(@PathVariable("id") Long id) {
        sysRoleService.delete(id);
        return R.ok();
    }

    /**
     * 查询角色已勾选的菜单 id 列表
     *
     * 【为什么单独开一个接口】
     *   打开"分配权限"弹窗时，前端需要一份"当前已勾选的 id 数组"来打勾；
     *   只返回 id 不返回整棵树，数据量小、渲染快。
     */
    @GetMapping("/{id}/menus")
    @RequiresPermission("system:role:assign")
    public R<List<Long>> menusOfRole(@PathVariable("id") Long id) {
        return R.ok(sysRoleService.menuIdsOfRole(id));
    }

    /**
     * 全部菜单树：给"分配权限"弹窗的树形勾选框用
     *
     * 【为什么要放在 /{id} 前面声明】
     *   "/menu-tree" 是固定文字路径，必须先于 "/{id}" 注册，
     *   否则会被当成 id 去查角色详情。
     */
    @GetMapping("/menu-tree")
    @RequiresPermission("system:role:assign")
    public R<List<MenuVO>> menuTree() {
        return R.ok(sysRoleService.menuTree());
    }
}
