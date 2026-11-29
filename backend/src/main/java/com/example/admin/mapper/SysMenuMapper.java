package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【文件职责】菜单 / 权限点表的数据访问接口：只负责"怎么和数据库打交道"
 * 【在架构中的位置】mapper 层（数据层），夹在 service 层和数据库之间。
 * 【初学者先看这里】继承 BaseMapper<SysMenu> 就有了一整套通用的增删改查方法。
 *               注意 SysMenu 没有 @TableLogic 字段，所以这里的 deleteById 是真正的物理删除。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {
}
