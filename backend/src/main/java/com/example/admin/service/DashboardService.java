package com.example.admin.service;

import com.example.admin.mapper.BizProductMapper;
import com.example.admin.mapper.SysMenuMapper;
import com.example.admin.mapper.SysRoleMapper;
import com.example.admin.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 【文件职责】
 * 仪表盘统计：数一数系统里有多少用户、多少角色、多少菜单、多少商品。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（GET /api/dashboard/stats），下游是 4 个 Mapper。
 *
 * 【初学者先看这里】
 * 1. 这个 Service 只做"统计数字"，没有任何业务规则，是最简单的 Service，
 *    适合作为读懂 service 层的入门样本。
 * 2. selectCount(null) 传 null 表示"不要任何 WHERE 条件"，直接数全表。
 * 3. ⚠️ 注意：用户表、角色表、商品表有 @TableLogic（逻辑删除），
 *    MyBatis-Plus 会自动给 selectCount 加上 deleted = 0，
 *    所以统计出来的都是"没被删掉的"数量；
 *    而 sys_menu 表**没有** deleted 字段，所以 menuCount 是菜单的总数。
 */
@Service
public class DashboardService {

    /** 用户表 Mapper */
    private final SysUserMapper sysUserMapper;
    /** 角色表 Mapper */
    private final SysRoleMapper sysRoleMapper;
    /** 菜单表 Mapper */
    private final SysMenuMapper sysMenuMapper;
    /** 商品表 Mapper */
    private final BizProductMapper bizProductMapper;

    /**
     * 【构造器注入】
     *
     * @param sysUserMapper    用户表 Mapper
     * @param sysRoleMapper    角色表 Mapper
     * @param sysMenuMapper    菜单表 Mapper
     * @param bizProductMapper 商品表 Mapper
     */
    @Autowired
    public DashboardService(SysUserMapper sysUserMapper,
                            SysRoleMapper sysRoleMapper,
                            SysMenuMapper sysMenuMapper,
                            BizProductMapper bizProductMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.bizProductMapper = bizProductMapper;
    }

    /**
     * 【统计数据】
     * 做什么：分别 count 四张表，把四个数字装进 Map 返回。
     *
     * 为什么用 LinkedHashMap 而不是 HashMap？
     * 因为 LinkedHashMap 会**保持插入顺序**，序列化出来的 JSON 里
     * userCount、roleCount、menuCount、productCount 的先后顺序是固定的，
     * 看日志和调试时更直观。
     *
     * 为什么返回值是 Map 而不是写一个 VO？
     * 因为这张仪表盘只有一个页面、四个数字，写一个专门的 VO 有点小题大做；
     * 如果以后要加统计项（比如"今日新增用户数"），往 Map 里 put 一行就行。
     *
     * @return 形如 { userCount=3, roleCount=3, menuCount=20, productCount=3 }
     */
    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        // selectCount(null)：null 表示不加任何查询条件，直接 count 全表
        stats.put("userCount", sysUserMapper.selectCount(null));
        stats.put("roleCount", sysRoleMapper.selectCount(null));
        stats.put("menuCount", sysMenuMapper.selectCount(null));
        stats.put("productCount", bizProductMapper.selectCount(null));
        return stats;
    }
}
