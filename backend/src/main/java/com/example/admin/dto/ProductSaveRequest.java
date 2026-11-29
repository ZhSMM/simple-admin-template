package com.example.admin.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 【文件职责】新增 / 修改商品时接收的参数
 * 【在架构中的位置】dto 层。这个类同时也是"业务模块模板"的样板：
 *               将来加自己的业务模块时，照着它的写法复制一份即可。
 * 【初学者先看这里】这个类的校验注解最完整，可以对照着看每个注解的作用：
 *               @NotBlank —— 不能为 null、不能为空串、不能全是空格
 *               @Size     —— 长度上限（超过就报错）
 *               @NotNull  —— 不能为 null（但可以是 0）
 *               @DecimalMin / @Min —— 数值下限
 */
public class ProductSaveRequest {

    /**
     * 商品名称。
     * 【为什么两个注解要一起写】@NotBlank 管"有没有填"，@Size 管"填得会不会太长"，
     * 两个关注点不同，所以要写两个注解。
     */
    @NotBlank(message = "名称不能为空")
    @Size(max = 100, message = "名称不能超过100字")
    private String name;

    /** 商品分类，例如"外设""家具" */
    private String category;

    /**
     * 商品价格。
     * 【为什么用 BigDecimal 而不是 Double】double 是浮点数，0.1 + 0.2 会算出
     * 0.30000000000000004，做金额计算必然出问题；BigDecimal 是精确定点数。
     * 【为什么写 @DecimalMin(value = "0.00")】DecimalMin 的默认值只能是小数，
     * 所以必须传字符串 "0.00"；这里表示价格不能小于 0。
     */
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能小于0")
    private BigDecimal price;

    /**
     * 库存数量。
     * 【@Min(value = 0)】表示不能是负数。
     */
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能小于0")
    private Integer stock;

    /** 状态：1 = 上架，0 = 下架 */
    private Integer status;

    /** 备注 */
    private String remark;

    // ==================== 下面手写 getter / setter ====================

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
}
