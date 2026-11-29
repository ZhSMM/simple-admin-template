package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.dto.RoleSaveRequest;
import com.example.admin.entity.SysMenu;
import com.example.admin.entity.SysRole;
import com.example.admin.entity.SysRoleMenu;
import com.example.admin.entity.SysUser;
import com.example.admin.entity.SysUserRole;
import com.example.admin.mapper.SysMenuMapper;
import com.example.admin.mapper.SysRoleMapper;
import com.example.admin.mapper.SysRoleMenuMapper;
import com.example.admin.mapper.SysUserMapper;
import com.example.admin.mapper.SysUserRoleMapper;
import com.example.admin.vo.MenuVO;
import com.example.admin.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 【文件职责】
 * 角色管理业务：角色的增删改查、角色勾选了哪些菜单（权限授权）、菜单树、角色编码查重。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（/api/system/roles/**），
 * 下游是 Mapper：角色表、角色-菜单关联表、菜单表、用户-角色关联表、用户表。
 *
 * 【初学者先看这里】
 * 1. 角色是权限的载体：给用户分配角色，给角色分配菜单，用户就间接拿到了菜单上的权限码。
 * 2. role_name（角色名，给人看）和 role_code（角色编码，给程序看）是两回事。
 *    程序判断"是不是超级管理员"用的是 role_code = 'admin'，改显示名不会影响程序逻辑。
 * 3. sys_role 有 @TableLogic（逻辑删除），sys_role_menu 没有（真删除）。
 */
@Service
public class SysRoleService {

    /** 时间格式化器 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 超级管理员的角色编码，这个角色不允许删 */
    private static final String ADMIN_ROLE_CODE = "admin";

    /** 角色表 Mapper */
    private final SysRoleMapper sysRoleMapper;
    /** 角色-菜单关联表 Mapper */
    private final SysRoleMenuMapper sysRoleMenuMapper;
    /** 菜单表 Mapper（组装菜单树用） */
    private final SysMenuMapper sysMenuMapper;
    /** 用户-角色关联表 Mapper（统计角色下有多少用户用） */
    private final SysUserRoleMapper sysUserRoleMapper;
    /** 用户表 Mapper（统计"还活着"的用户数量用） */
    private final SysUserMapper sysUserMapper;

    /**
     * 【构造器注入】
     *
     * @param sysRoleMapper     角色表 Mapper
     * @param sysRoleMenuMapper 角色-菜单关联表 Mapper
     * @param sysMenuMapper     菜单表 Mapper
     * @param sysUserRoleMapper 用户-角色关联表 Mapper
     * @param sysUserMapper     用户表 Mapper
     */
    @Autowired
    public SysRoleService(SysRoleMapper sysRoleMapper,
                          SysRoleMenuMapper sysRoleMenuMapper,
                          SysMenuMapper sysMenuMapper,
                          SysUserRoleMapper sysUserRoleMapper,
                          SysUserMapper sysUserMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysUserMapper = sysUserMapper;
    }

    /* ==========================================================
     * 一、查询
     * ========================================================== */

    /**
     * 【分页查询角色】
     * 做什么：角色名模糊查、状态精确查，按创建时间倒序分页。
     *
     * 为什么每条记录都要查一次它勾选了哪些菜单？
     * 因为前端角色列表要显示"该角色已有多少个菜单"，而且编辑弹窗要回显勾选状态。
     * 这里用"先取出当前页所有角色的 id → 一次性 in 查关联表"的办法，
     * 避免每条记录都查一次数据库（N+1 问题）。
     *
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @param roleName 角色名，模糊匹配（可为空）
     * @param status   状态：1 正常 0 停用（可为空表示不限）
     * @return 分页结果
     */
    public PageResult<RoleVO> page(long pageNum, long pageSize, String roleName, Integer status) {
        Page<SysRole> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(roleName), SysRole::getRoleName, roleName)
                .eq(status != null, SysRole::getStatus, status)
                .orderByDesc(SysRole::getCreateTime);

        sysRoleMapper.selectPage(page, wrapper);

        List<SysRole> roles = page.getRecords();
        List<RoleVO> voList = new ArrayList<>();
        if (!roles.isEmpty()) {
            // 一次性查出这一页所有角色的 menuIds
            Map<Long, List<Long>> menuIdMap = menuIdsByRoleId(roles);
            for (SysRole role : roles) {
                RoleVO vo = toRoleVO(role);
                List<Long> menuIds = menuIdMap.get(role.getId());
                vo.setMenuIds(menuIds == null ? new ArrayList<>() : menuIds);
                voList.add(vo);
            }
        }

        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 【查询角色详情】
     * 做什么：按 id 查一个角色，返回带 menuIds 的 RoleVO。
     *
     * @param id 角色 id
     * @return 角色详情
     */
    public RoleVO getById(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }
        RoleVO vo = toRoleVO(role);
        vo.setMenuIds(menuIdsOfRole(id));
        return vo;
    }

    /**
     * 【查角色已勾选的菜单 id】
     * 做什么：返回该角色勾选的所有菜单 id，例如 [1, 10, 11]。
     *
     * 这个接口给"编辑角色"弹窗用：前端拿到已勾选的 id，
     * 再和菜单树（menuTree）对照，就能把树上的勾选框还原成"已选"状态。
     *
     * @param roleId 角色 id
     * @return 菜单 id 列表（可能为空列表）
     */
    public List<Long> menuIdsOfRole(Long roleId) {
        List<SysRoleMenu> list = sysRoleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        List<Long> menuIds = new ArrayList<>();
        for (SysRoleMenu roleMenu : list) {
            menuIds.add(roleMenu.getMenuId());
        }
        return menuIds;
    }

    /**
     * 【全部菜单树（授权用）】
     * 做什么：查所有菜单，按父子关系组装成一棵树返回。
     *
     * 为什么树要自己组装，不能一条 SQL 搞定？
     * 因为树的层数不固定，用 SQL 递归（CTE）在各数据库写法还不一样；
     * 而菜单只有几十条，一次查出来在 Java 里拼树最直观、最容易讲明白。
     *
     * 拼树的思路（三步）：
     * 1. 先把所有菜单转成 VO，children 先设成空数组；
     * 2. 再遍历一遍：找到"我的父亲"，把自己塞进父亲的 children；
     *    找不到父亲的（parentId = 0 或者父亲不存在）就当作根节点；
     * 3. 这样一层层"挂"上去，就得到一棵树。
     *
     * @return 菜单树
     */
    public List<MenuVO> menuTree() {
        List<SysMenu> menus = sysMenuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));

        // 第 1 步：全部转成 VO，并建立 id → VO 的索引
        Map<Long, MenuVO> voMap = new HashMap<>();
        for (SysMenu menu : menus) {
            MenuVO vo = toMenuVO(menu);
            // children 一定要初始化成空数组，不能是 null，
            // 否则前端 JSON 里会是 "children": null，渲染会报错
            vo.setChildren(new ArrayList<>());
            voMap.put(menu.getId(), vo);
        }

        // 第 2 步：把每个节点挂到它父亲下面
        List<MenuVO> roots = new ArrayList<>();
        for (SysMenu menu : menus) {
            MenuVO vo = voMap.get(menu.getId());
            Long parentId = menu.getParentId();
            MenuVO parent = (parentId == null) ? null : voMap.get(parentId);
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                // parentId = 0（顶级）或父节点不存在 → 当作根节点
                roots.add(vo);
            }
        }
        return roots;
    }

    /**
     * 【角色编码是否已存在】
     * 做什么：查一下有没有角色用了这个编码。
     *
     * @param roleCode 角色编码
     * @return true 表示已存在
     */
    public boolean existsByRoleCode(String roleCode) {
        if (!StringUtils.hasText(roleCode)) {
            return false;
        }
        Long count = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, roleCode));
        return count != null && count > 0;
    }

    /**
     * 【统计角色下有多少用户】
     * 做什么：数一数还有多少个"活着的"用户挂在这个角色上。
     *
     * 为什么要绕一层用户表？
     * 因为用户表是逻辑删除的：某个用户被删了以后，sys_user_role 里还会残留一行。
     * 如果只数关联表，会把"已删除的用户"也算进去，
     * 结果就是"用户都删干净了却还提示该角色下有用户、删不掉"。
     * 所以先用关联表拿到用户 id，再去用户表 count —— MyBatis-Plus 会自动加 deleted = 0。
     *
     * @param roleId 角色 id
     * @return 用户数量
     */
    public long countUsersByRole(Long roleId) {
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, roleId));
        if (userRoles.isEmpty()) {
            return 0L;
        }
        List<Long> userIds = new ArrayList<>();
        for (SysUserRole userRole : userRoles) {
            if (!userIds.contains(userRole.getUserId())) {
                userIds.add(userRole.getUserId());
            }
        }
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().in(SysUser::getId, userIds));
        return count == null ? 0L : count;
    }

    /* ==========================================================
     * 二、新增 / 修改 / 删除
     * ========================================================== */

    /**
     * 【新增角色】
     * 做什么：校验角色编码唯一 → 存角色 → 把勾选的菜单写进 sys_role_menu。
     *
     * 为什么角色编码必须唯一？
     * 因为程序判断权限靠编码（比如 role_code = 'admin' 直接放行全部权限），
     * 两个角色用同一个编码会让权限判断出现歧义。
     *
     * @param req 新增角色的表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void create(RoleSaveRequest req) {
        if (existsByRoleCode(req.getRoleCode())) {
            throw new BusinessException(400, "角色编码已存在");
        }

        SysRole role = new SysRole();
        role.setRoleName(req.getRoleName());
        role.setRoleCode(req.getRoleCode());
        role.setStatus(req.getStatus());
        role.setRemark(req.getRemark());
        LocalDateTime now = LocalDateTime.now();
        role.setCreateTime(now);
        role.setUpdateTime(now);

        // insert 之后主键会回填到 role.getId()
        sysRoleMapper.insert(role);

        // 保存这个角色勾选的菜单
        saveRoleMenus(role.getId(), req.getMenuIds());
    }

    /**
     * 【修改角色】
     * 做什么：改角色信息 + 重建菜单授权关系。
     *
     * 为什么查重时要排除自己？
     * 因为编辑页面不修改编码时，提交上来的编码和它自己一样，
     * 如果不排除，查重一定"已存在"，任何一次编辑都会报错。
     *
     * @param id  角色 id
     * @param req 表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, RoleSaveRequest req) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }

        // 角色编码查重（排除自己）
        String newCode = req.getRoleCode();
        if (StringUtils.hasText(newCode) && !newCode.equals(role.getRoleCode())
                && existsByRoleCode(newCode)) {
            throw new BusinessException(400, "角色编码已存在");
        }

        role.setRoleName(req.getRoleName());
        role.setRoleCode(newCode);
        role.setStatus(req.getStatus());
        role.setRemark(req.getRemark());
        role.setUpdateTime(LocalDateTime.now());
        sysRoleMapper.updateById(role);

        // 重建授权：先删掉这个角色原有的全部菜单关联，再插入新的
        sysRoleMenuMapper.delete(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        saveRoleMenus(id, req.getMenuIds());
    }

    /**
     * 【删除角色】
     * 做什么：删角色，同时删掉它的菜单授权记录。
     *
     * 为什么有两个"不允许删"？
     * 1. 超级管理员（role_code = admin）不能删：它是权限体系的根，
     *    删了整个系统就没有能管别人的角色了。
     * 2. 角色下还有用户不能删：删了角色，这些用户会突然变成"没有角色"的人，
     *    权限凭空消失，属于误操作。
     *
     * @param id 角色 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(404, "角色不存在");
        }
        if (ADMIN_ROLE_CODE.equals(role.getRoleCode())) {
            throw new BusinessException(400, "超级管理员角色不允许删除");
        }
        if (countUsersByRole(id) > 0) {
            throw new BusinessException(400, "该角色下存在用户，无法删除");
        }

        // 授权记录是真删除（这张表没有 @TableLogic）
        sysRoleMenuMapper.delete(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        // 角色本身是逻辑删除
        sysRoleMapper.deleteById(id);
    }

    /* ==========================================================
     * 三、内部私有辅助方法
     * ========================================================== */

    /**
     * 【保存角色的菜单授权】
     *
     * @param roleId  角色 id
     * @param menuIds 菜单 id 列表（可为空）
     */
    private void saveRoleMenus(Long roleId, List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        for (Long menuId : menuIds) {
            SysRoleMenu roleMenu = new SysRoleMenu();
            roleMenu.setRoleId(roleId);
            roleMenu.setMenuId(menuId);
            sysRoleMenuMapper.insert(roleMenu);
        }
    }

    /**
     * 【批量查"角色 id → 菜单 id 列表"的映射】
     *
     * @param roles 角色列表
     * @return key=角色 id，value=该角色勾选的菜单 id 列表
     */
    private Map<Long, List<Long>> menuIdsByRoleId(List<SysRole> roles) {
        Map<Long, List<Long>> result = new HashMap<>();
        if (roles == null || roles.isEmpty()) {
            return result;
        }
        List<Long> roleIds = new ArrayList<>();
        for (SysRole role : roles) {
            roleIds.add(role.getId());
        }
        List<SysRoleMenu> list = sysRoleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds));
        for (SysRoleMenu roleMenu : list) {
            result.computeIfAbsent(roleMenu.getRoleId(), key -> new ArrayList<>())
                    .add(roleMenu.getMenuId());
        }
        return result;
    }

    /**
     * 【实体转 VO（角色）】
     *
     * @param role 角色实体
     * @return 角色 VO
     */
    private RoleVO toRoleVO(SysRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleName(role.getRoleName());
        vo.setRoleCode(role.getRoleCode());
        vo.setStatus(role.getStatus());
        vo.setRemark(role.getRemark());
        vo.setCreateTime(role.getCreateTime() == null ? null : role.getCreateTime().format(TIME_FORMATTER));
        return vo;
    }

    /**
     * 【实体转 VO（菜单）】
     *
     * @param menu 菜单实体
     * @return 菜单 VO（children 还没填，由拼树的地方补）
     */
    private MenuVO toMenuVO(SysMenu menu) {
        MenuVO vo = new MenuVO();
        vo.setId(menu.getId());
        vo.setParentId(menu.getParentId());
        vo.setMenuName(menu.getMenuName());
        vo.setMenuType(menu.getMenuType());
        vo.setPath(menu.getPath());
        vo.setIcon(menu.getIcon());
        vo.setPerms(menu.getPerms());
        vo.setSort(menu.getSort());
        vo.setStatus(menu.getStatus());
        return vo;
    }
}
