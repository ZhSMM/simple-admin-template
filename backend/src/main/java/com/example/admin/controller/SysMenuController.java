package com.example.admin.controller;

import com.example.admin.common.R;
import com.example.admin.dto.MenuSaveRequest;
import com.example.admin.security.RequiresPermission;
import com.example.admin.service.SysMenuService;
import com.example.admin.vo.MenuVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 【文件职责】菜单管理接口，对应前端「系统管理 → 菜单管理」页面
 * 【在架构中的位置】controller 层，路径前缀 /api/system/menus；
 *                菜单表同时存"页面菜单"和"按钮权限点"，是整个权限体系的源头
 * 【初学者先看这里】菜单有三种类型：M 目录（只分组）、C 菜单（有点击页面）、F 按钮（没有页面，
 *                只提供一个权限码字符串）。前端侧边栏和后端 @RequiresPermission 用的是同一批权限码
 */
@RestController
@RequestMapping("/api/system/menus")
public class SysMenuController {

    /** 注入业务层。手写构造器是因为本项目不用 Lombok */
    private final SysMenuService sysMenuService;

    public SysMenuController(SysMenuService sysMenuService) {
        this.sysMenuService = sysMenuService;
    }

    /**
     * 查询菜单树（父子嵌套结构）
     *
     * 【为什么这个接口不带分页】
     *   菜单是一棵树，总量很小（几十条），一次性全给前端最省事；
     *   前端拿到树之后自行展开/收起，比分页更符合使用习惯。
     */
    @GetMapping
    @RequiresPermission("system:menu:list")
    public R<List<MenuVO>> tree() {
        return R.ok(sysMenuService.tree());
    }

    /**
     * 查询菜单详情
     *
     * 【详情返回的是节点本身】
     *   编辑弹窗要拿到 path、icon、perms、sort 这些字段，
     *   父节点信息（parentId）也包含在 MenuVO 里。
     */
    @GetMapping("/{id}")
    @RequiresPermission("system:menu:list")
    public R<MenuVO> getById(@PathVariable("id") Long id) {
        return R.ok(sysMenuService.getById(id));
    }

    /**
     * 新增菜单
     *
     * 【为什么 menuType 是必填的】
     *   目录 / 菜单 / 按钮三种类型的字段要求不一样：
     *   按钮不需要 path 和 icon，目录不需要 perms。类型先定下来，
     *   后面校验才知道该要求哪些字段。
     */
    @PostMapping
    @RequiresPermission("system:menu:add")
    public R<Void> create(@Valid @RequestBody MenuSaveRequest request) {
        sysMenuService.create(request);
        return R.ok();
    }

    /**
     * 修改菜单
     *
     * 【parentId 也能改】
     *   允许把菜单拖到另一个父节点下；能不能改由 Service 判断（比如不能挂到自己下面）。
     */
    @PutMapping("/{id}")
    @RequiresPermission("system:menu:edit")
    public R<Void> update(@PathVariable("id") Long id, @Valid @RequestBody MenuSaveRequest request) {
        sysMenuService.update(id, request);
        return R.ok();
    }

    /**
     * 删除菜单
     *
     * 【为什么"有子菜单不能删"这条规则不在 Controller 里】
     *   那是业务规则，应该写在 Service：所有调用这个规则的入口都会自动生效，
     *   而不是只有这一个 HTTP 接口才知道。
     */
    @DeleteMapping("/{id}")
    @RequiresPermission("system:menu:remove")
    public R<Void> delete(@PathVariable("id") Long id) {
        sysMenuService.delete(id);
        return R.ok();
    }

    /**
     * 查询全部权限码
     *
     * 【这个接口给谁用】
     *   供"角色授权"等界面展示权限码清单，或者给开发者排查"这个按钮到底该配哪个权限码"。
     * 【为什么要放在 /{id} 前面声明】
     *   "/permissions" 是固定文字路径，必须先于 "/{id}" 注册，避免被当成 id。
     */
    @GetMapping("/permissions")
    @RequiresPermission("system:menu:list")
    public R<List<String>> permissions() {
        return R.ok(sysMenuService.allPermissions());
    }
}
