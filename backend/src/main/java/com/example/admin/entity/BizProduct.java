package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 【文件职责】商品表 biz_product 的实体类：数据库里的一行商品记录，对应这里的一个 BizProduct 对象
 * 【在架构中的位置】entity 层（数据层的最底下一层），由 mapper 层负责读写数据库。
 * 【初学者先看这里】这张表是"业务表模板"，它不属于 sys_ 开头的系统管理范畴，
 *               而是演示一个普通业务模块（商品管理）该怎么建表、写实体。
 *               将来你自己加业务模块时，照着这一套抄一遍就行。
 */
@TableName("biz_product")
public class BizProduct {

    /**
     * 主键 id，由数据库自增生成。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 商品名称，例如"机械键盘" */
    private String name;

    /** 商品分类，例如"外设""家具"。用于按分类筛选，所以数据库上给它加了索引 */
    private String category;

    /**
     * 商品价格，对应数据库的 DECIMAL(10,2) 列。
     * 【为什么用 BigDecimal 而不是 double / Double】
     *   double 是浮点数（本质是二进制近似值），0.1 + 0.2 会算出 0.30000000000000004，
     *   用它算钱会出现"少一分/多一分"的经典问题，而且这种误差会不断累积。
     *   BigDecimal 是精确定点数，存 19.99 就是 19.99，做金额计算必须用它。
     *   【小坑】new BigDecimal(19.99) 会先把 double 变成 0.19999999999999998 再转，
     *   所以一定要用 new BigDecimal("19.99")（传字符串）。
     */
    private BigDecimal price;

    /** 库存数量，不能为负数 */
    private Integer stock;

    /**
     * 状态：1 = 上架（在页面上能买到），0 = 下架。
     */
    private Integer status;

    /** 备注，管理员随手写点什么 */
    private String remark;

    /** 创建时间，对应数据库的 DATETIME 列 */
    private LocalDateTime createTime;

    /** 更新时间，每次修改记录时由 Service 层刷新 */
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0 = 没删除，1 = 已删除。
     * 【@TableLogic 的作用】查询自动带 deleted = 0；deleteById 时改成 UPDATE 标记删除。
     */
    @TableLogic
    private Integer deleted;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok】见 SysUser 类里的说明：本项目刻意让 getter/setter 手写可见。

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

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
