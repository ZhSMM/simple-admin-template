package com.example.admin.controller;

import com.example.admin.common.PageResult;
import com.example.admin.common.R;
import com.example.admin.dto.ProductSaveRequest;
import com.example.admin.security.RequiresPermission;
import com.example.admin.service.BizProductService;
import com.example.admin.vo.ProductVO;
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
 * 【文件职责】商品管理接口，对应前端「示例模块 → 商品管理」页面
 *
 * ⭐ 本类是本项目的**功能模板**：新增业务模块时照抄这个类的 6 个接口即可，
 *   只需改 URL 前缀、权限码前缀和 DTO/VO 类型。
 *   （配套步骤见 docs/04-功能模板.md）
 *
 * 【在架构中的位置】controller 层，路径前缀 /api/demo/products；
 *                它是"一个完整业务模块"的最短样板：实体 → Mapper → Service → Controller → DTO/VO
 * 【初学者先看这里】本类和 SysUserController 的结构几乎一模一样，区别只有三处：
 *                ① Service 换成 BizProductService；② DTO/VO 换成 Product 系列；
 *                ③ 权限码前缀从 system: 换成 demo:
 */
@RestController
@RequestMapping("/api/demo/products")
public class BizProductController {

    /** 注入业务层。手写构造器是因为本项目不用 Lombok */
    private final BizProductService bizProductService;

    public BizProductController(BizProductService bizProductService) {
        this.bizProductService = bizProductService;
    }

    /**
     * 分页查询商品（支持按名称模糊、分类精确、状态过滤）
     *
     * 【三个查询条件的区别】
     *   name 是模糊匹配（"键盘" 能搜出 "机械键盘"），category 是精确匹配，
     *   status 是状态过滤；Service 里决定用哪种 SQL 条件。
     */
    @GetMapping
    @RequiresPermission("demo:product:list")
    public R<PageResult<ProductVO>> page(
            @RequestParam(name = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(name = "pageSize", defaultValue = "10") long pageSize,
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "status", required = false) Integer status) {
        return R.ok(bizProductService.page(pageNum, pageSize, name, category, status));
    }

    /**
     * 查询商品详情
     *
     * 【为什么详情也要加权限码】
     *   权限码管的是"接口"，不是"页面"。能看列表不代表能看单条详情。
     */
    @GetMapping("/{id}")
    @RequiresPermission("demo:product:list")
    public R<ProductVO> getById(@PathVariable("id") Long id) {
        return R.ok(bizProductService.getById(id));
    }

    /**
     * 新增商品
     *
     * 【@Valid @RequestBody 做了什么】
     *   @RequestBody 把 JSON 转成 ProductSaveRequest；
     *   @Valid 按字段上的注解校验（名称不能为空、价格不能为负等），
     *   校验不通过直接返回 400，不会进入 Service。
     */
    @PostMapping
    @RequiresPermission("demo:product:add")
    public R<Void> create(@Valid @RequestBody ProductSaveRequest request) {
        bizProductService.create(request);
        return R.ok();
    }

    /**
     * 修改商品
     *
     * 【为什么 id 放路径、字段放请求体】
     *   id 决定"改哪一条"，请求体决定"改成什么样"，分开写不会互相串味。
     */
    @PutMapping("/{id}")
    @RequiresPermission("demo:product:edit")
    public R<Void> update(@PathVariable("id") Long id, @Valid @RequestBody ProductSaveRequest request) {
        bizProductService.update(id, request);
        return R.ok();
    }

    /**
     * 删除商品（单个，逻辑删除）
     *
     * 【逻辑删除在哪一层做】
     *   在 Service / Mapper 层（数据库里把 deleted 置 1），Controller 不需要关心。
     */
    @DeleteMapping("/{id}")
    @RequiresPermission("demo:product:remove")
    public R<Void> delete(@PathVariable("id") Long id) {
        bizProductService.delete(id);
        return R.ok();
    }

    /**
     * 批量删除商品
     *
     * 【为什么放在 /{id} 前面声明】
     *   字面量路径 "/batch" 比 "/{id}" 更具体，先声明可以避免路由歧义。
     * 【前端怎么传】
     *   DELETE /api/demo/products/batch?ids=1,2,3，
     *   Spring 会把逗号分隔的字符串自动拆成 List<Long>。
     */
    @DeleteMapping("/batch")
    @RequiresPermission("demo:product:remove")
    public R<Void> batchDelete(@RequestParam(name = "ids") List<Long> ids) {
        bizProductService.batchDelete(ids);
        return R.ok();
    }
}
