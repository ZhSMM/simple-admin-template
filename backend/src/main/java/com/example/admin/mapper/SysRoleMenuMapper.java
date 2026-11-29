package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【文件职责】角色-菜单关联表的数据访问接口
 * 【在架构中的位置】mapper 层（数据层），夹在 service 层和数据库之间。
 * 【初学者先看这里】这个接口虽然继承 BaseMapper，但 SysRoleMenu 没有单列主键，
 *               所以 insert 和"按条件删除"（delete(Wrappers.lambdaQuery()...)）能用，
 *               selectById / updateById / deleteById 这类"按主键操作"的方法不能用。
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {
}
