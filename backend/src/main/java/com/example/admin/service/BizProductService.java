package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.ProductSaveRequest;
import com.example.admin.entity.BizProduct;
import com.example.admin.mapper.BizProductMapper;
import com.example.admin.vo.ProductVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 【文件职责】
 * 商品管理业务（功能模板示例）：分页查商品、商品增删改查、批量删除。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（/api/demo/products/**），下游是 BizProductMapper。
 *
 * 【初学者先看这里】
 * 1. ⭐ 这个类是整个项目的"功能模板"：
 *    以后要新增别的业务模块（比如订单、新闻），
 *    照着「实体 + Mapper + Service + Controller + 前端页面」复制一套就行。
 * 2. 它和前面的 SysUserService / SysRoleService 有一个明显区别：
 *    商品表**不涉及权限**，所以没有"用户-角色"这种桥表，Service 也就简单很多。
 * 3. biz_product 有 @TableLogic（逻辑删除）：deleteById 会被自动改成
 *    `UPDATE biz_product SET deleted = 1 WHERE id = ?`，**不要自己再写 deleted 条件**。
 */
@Service
public class BizProductService {

    /** 时间格式化器 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 商品表 Mapper */
    private final BizProductMapper bizProductMapper;

    /**
     * 【构造器注入】
     *
     * @param bizProductMapper 商品表 Mapper
     */
    @Autowired
    public BizProductService(BizProductMapper bizProductMapper) {
        this.bizProductMapper = bizProductMapper;
    }

    /**
     * 【分页查询商品】
     * 做什么：名称模糊查、分类精确查、状态精确查，按创建时间倒序分页。
     *
     * 为什么名称用 like、分类用 eq？
     * 名称是自由文本，用户只记得大概，"键盘"要能搜出"机械键盘"，所以用 like；
     * 分类是固定选项（外设/家具/...），必须精确匹配，用 eq 还能走索引。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param name     商品名称，模糊匹配（可为空）
     * @param category 分类，精确匹配（可为空）
     * @param status   状态：1 上架 0 下架（可为空表示不限）
     * @return 分页结果
     */
    public PageResult<ProductVO> page(long pageNum, long pageSize, String name, String category, Integer status) {
        Page<BizProduct> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<BizProduct> wrapper = new LambdaQueryWrapper<BizProduct>()
                .like(StringUtils.hasText(name), BizProduct::getName, name)
                .eq(StringUtils.hasText(category), BizProduct::getCategory, category)
                .eq(status != null, BizProduct::getStatus, status)
                .orderByDesc(BizProduct::getCreateTime);

        bizProductMapper.selectPage(page, wrapper);

        List<ProductVO> voList = new ArrayList<>();
        for (BizProduct product : page.getRecords()) {
            voList.add(toProductVO(product));
        }

        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 【查询商品详情】
     * 做什么：按 id 查一个商品。
     *
     * @param id 商品 id
     * @return 商品详情
     */
    public ProductVO getById(Long id) {
        BizProduct product = bizProductMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        return toProductVO(product);
    }

    /**
     * 【新增商品】
     * 做什么：存一条商品记录，同时写入创建时间和更新时间。
     *
     * 为什么创建时间和更新时间都要写？
     * 因为数据库层面这两个字段没有默认值（DEFAULT CURRENT_TIMESTAMP），
     * 不手动赋值的话它们会是 null，页面上就显示不出时间。
     *
     * @param req 新增商品的表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void create(ProductSaveRequest req) {
        BizProduct product = new BizProduct();
        product.setName(req.getName());
        product.setCategory(req.getCategory());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());
        product.setStatus(req.getStatus());
        product.setRemark(req.getRemark());
        LocalDateTime now = LocalDateTime.now();
        product.setCreateTime(now);
        product.setUpdateTime(now);
        bizProductMapper.insert(product);
    }

    /**
     * 【修改商品】
     * 做什么：更新商品字段，并刷新更新时间。
     *
     * 为什么修改时**不碰**创建时间？
     * 因为创建时间表示"这条记录是什么时候诞生的"，一旦变了就失去意义；
     * 而且列表是按创建时间倒序排的，如果每次编辑都刷新创建时间，
     * 刚改过的那条商品就会莫名其妙地跳到列表最前面。
     *
     * @param id  商品 id
     * @param req 表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProductSaveRequest req) {
        BizProduct product = bizProductMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        product.setName(req.getName());
        product.setCategory(req.getCategory());
        product.setPrice(req.getPrice());
        product.setStock(req.getStock());
        product.setStatus(req.getStatus());
        product.setRemark(req.getRemark());
        // 只更新"更新时间"，创建时间保持原样
        product.setUpdateTime(LocalDateTime.now());
        bizProductMapper.updateById(product);
    }

    /**
     * 【删除商品】
     * 做什么：删掉一个商品（逻辑删除）。
     *
     * @param id 商品 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        BizProduct product = bizProductMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在");
        }
        // 有 @TableLogic，这行代码会被 MyBatis-Plus 翻译成 UPDATE ... SET deleted = 1
        bizProductMapper.deleteById(id);
    }

    /**
     * 【批量删除商品】
     * 做什么：一次删多个商品（逻辑删除）。
     *
     * @param ids 商品 id 列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // deleteByIds 对有 @TableLogic 的表同样会自动变成逻辑删除
        // （旧名 deleteBatchIds 在 MyBatis-Plus 3.5.7 已被标记过时，新旧等价）
        bizProductMapper.deleteByIds(ids);
    }

    /**
     * 【实体转 VO（商品）】
     * 做什么：把商品实体转成前端要的 ProductVO，主要是格式化时间。
     *
     * @param product 商品实体
     * @return 商品 VO
     */
    private ProductVO toProductVO(BizProduct product) {
        ProductVO vo = new ProductVO();
        vo.setId(product.getId());
        vo.setName(product.getName());
        vo.setCategory(product.getCategory());
        vo.setPrice(product.getPrice());
        vo.setStock(product.getStock());
        vo.setStatus(product.getStatus());
        vo.setRemark(product.getRemark());
        vo.setCreateTime(formatTime(product.getCreateTime()));
        vo.setUpdateTime(formatTime(product.getUpdateTime()));
        return vo;
    }

    /**
     * 【时间格式化】
     *
     * @param time 时间
     * @return "2026-01-01 10:00:00" 形式的字符串；时间为 null 时返回 null
     */
    private String formatTime(LocalDateTime time) {
        return time == null ? null : time.format(TIME_FORMATTER);
    }
}
