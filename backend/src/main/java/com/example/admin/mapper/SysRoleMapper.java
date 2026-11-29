package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【文件职责】角色表的数据访问接口：只负责"怎么和数据库打交道"，不写任何业务规则
 * 【在架构中的位置】mapper 层（数据层），夹在 service 层和数据库之间。
 * 【初学者先看这里】继承 BaseMapper<SysRole> 就有了一整套通用的增删改查方法，
 *               不用自己写 SQL，也不用建 XML 映射文件。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {
}
