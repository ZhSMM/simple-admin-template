package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.BizProduct;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【文件职责】商品表的数据访问接口：只负责"怎么和数据库打交道"
 * 【在架构中的位置】mapper 层（数据层），夹在 service 层和数据库之间。
 * 【初学者先看这里】继承 BaseMapper<BizProduct> 就有了一整套通用的增删改查方法。
 *               以后加自己的业务模块时，照着这个接口复制一份改掉泛型就行。
 */
@Mapper
public interface BizProductMapper extends BaseMapper<BizProduct> {
}
