package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 【文件职责】用户表的数据访问接口：只负责"怎么和数据库打交道"，不写任何业务规则
 * 【在架构中的位置】mapper 层（数据层），夹在 service 层和数据库之间。
 *               上一行是 service 层（决定"该不该删""密码要不要加密"），
 *               下一行是数据库（真正执行 SQL 的地方）。
 * 【初学者先看这里】继承 BaseMapper<SysUser> 之后，insert / deleteById / selectById /
 *               selectList / updateById 等 18 个通用方法就自动有了，一个 SQL 都不用写。
 *               以后真遇到复杂查询（比如多表 join），再在这个接口里加自定义方法。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
