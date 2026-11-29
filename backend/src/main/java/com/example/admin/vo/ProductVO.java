package com.example.admin.vo;

import java.math.BigDecimal;

/**
 * 【文件职责】返回给前端的商品信息
 * 【在架构中的位置】vo 层。这是"业务模块"的 VO 样板，
 *               将来加自己的业务模块时，照着它复制一份改字段名即可。
 * 【初学者先看这里】对比一下实体 BizProduct 和这个 VO：
 *               实体里有 deleted（逻辑删除标记），VO 里没有——
 *               因为前端不需要知道、也不该关心这条数据是不是被标记删除了；
 *               实体里有 LocalDateTime，VO 里是格式化好的 String。
 */
public class ProductVO {

    /** 商品 id */
    private Long id;

    /** 商品名称，例如"机械键盘" */
    private String name;

    /** 商品分类，例如"外设" */
    private String category;

    /**
     * 商品价格。
     * 【为什么仍然是 BigDecimal】金额一旦用 double 就容易出现精度误差，
     * 前端拿到的 JSON 里也会带上 299.00000000000006 这种尾巴，
     * 用 BigDecimal 序列化出来就是干净的 299.00。
     */
    private BigDecimal price;

    /** 库存数量 */
    private Integer stock;

    /** 状态：1 = 上架，0 = 下架 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间，形如 2026-01-01 10:00:00 */
    private String createTime;

    /** 更新时间，形如 2026-01-01 10:00:00 */
    private String updateTime;

    // ==================== 下面手写 getter / setter ====================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
