package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.common.BusinessException;
import com.example.admin.dto.MenuSaveRequest;
import com.example.admin.entity.SysMenu;
import com.example.admin.entity.SysRoleMenu;
import com.example.admin.mapper.SysMenuMapper;
import com.example.admin.mapper.SysRoleMenuMapper;
import com.example.admin.vo.MenuVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 【文件职责】
 * 菜单/权限点管理业务：菜单树、菜单增删改查、全部权限码列表。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（/api/system/menus/**），
 * 下游是 Mapper：菜单表、角色-菜单关联表。
 *
 * 【初学者先看这里】
 * 1. sys_menu 表里存了三类东西：目录（M）、菜单（C）、按钮（F）。
 *    按钮没有页面，它存在的唯一意义就是提供一个权限码字符串。
 * 2. sys_menu **没有 @TableLogic**（没有 deleted 字段），所以这里的删除是**真删除**，
 *    菜单被删了就真的没了。
 * 3. 菜单是用 parent_id 组成树的：parent_id = 0 表示顶级，
 *    parent_id = 10 表示"我的父亲是 id 为 10 的那个菜单"。
 */
@Service
public class SysMenuService {

    /** 菜单表 Mapper */
    private final SysMenuMapper sysMenuMapper;
    /** 角色-菜单关联表 Mapper（删菜单时要一起清理授权记录） */
    private final SysRoleMenuMapper sysRoleMenuMapper;

    /**
     * 【构造器注入】
     *
     * @param sysMenuMapper     菜单表 Mapper
     * @param sysRoleMenuMapper 角色-菜单关联表 Mapper
     */
    @Autowired
    public SysMenuService(SysMenuMapper sysMenuMapper, SysRoleMenuMapper sysRoleMenuMapper) {
        this.sysMenuMapper = sysMenuMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
    }

    /**
     * 【菜单树列表】
     * 做什么：查所有菜单，按父子关系组装成一棵树返回。
     *
     * 为什么这里要自己写一份拼树代码，而不是复用 SysRoleService 的 menuTree()？
     * 因为如果 RoleService 调 MenuService（或反过来），两个 Service 就互相依赖了，
     * 改一处容易牵连另一处，也会让初学者分不清谁该负责什么。
     * 这里两份代码逻辑一样，但各自独立、各自好读。
     *
     * 拼树三步：
     * 1. 全部转成 VO，children 初始化成空数组；
     * 2. 遍历一遍找父亲，把我挂到父亲下面；
     * 3. 找不到父亲的（parentId = 0）就是根节点。
     *
     * @return 菜单树
     */
    public List<MenuVO> tree() {
        List<SysMenu> menus = sysMenuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort).orderByAsc(SysMenu::getId));

        // 第 1 步：转成 VO 并建立 id → VO 的索引
        Map<Long, MenuVO> voMap = new HashMap<>();
        for (SysMenu menu : menus) {
            MenuVO vo = toMenuVO(menu);
            // children 必须是空数组而不是 null，前端渲染才不出错
            vo.setChildren(new ArrayList<>());
            voMap.put(menu.getId(), vo);
        }

        // 第 2 步：挂到父亲下面
        List<MenuVO> roots = new ArrayList<>();
        for (SysMenu menu : menus) {
            MenuVO vo = voMap.get(menu.getId());
            Long parentId = menu.getParentId();
            MenuVO parent = (parentId == null) ? null : voMap.get(parentId);
            if (parent != null) {
                parent.getChildren().add(vo);
            } else {
                roots.add(vo);
            }
        }
        return roots;
    }

    /**
     * 【查询菜单详情】
     * 做什么：按 id 查一个菜单。
     *
     * @param id 菜单 id
     * @return 菜单详情
     */
    public MenuVO getById(Long id) {
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(404, "菜单不存在");
        }
        return toMenuVO(menu);
    }

    /**
     * 【全部权限码列表】
     * 做什么：把所有菜单上的 perms（权限码）收集成一个字符串列表返回。
     *
     * 为什么只取 perms 不为空的？
     * 因为目录（M）和很多菜单（C）的 perms 是空的（它们只是页面，没有按钮权限），
     * 把空串也放进列表里，前端拿去做权限校验会永远匹配不上，纯属噪音。
     *
     * @return 权限码列表，例如 ["system:user:list", "system:user:add"]
     */
    public List<String> allPermissions() {
        List<SysMenu> menus = sysMenuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>()
                        .isNotNull(SysMenu::getPerms)
                        .ne(SysMenu::getPerms, "")
                        .orderByAsc(SysMenu::getId));
        List<String> permissions = new ArrayList<>();
        for (SysMenu menu : menus) {
            permissions.add(menu.getPerms());
        }
        return permissions;
    }

    /**
     * 【是否有子菜单】
     * 做什么：看看这个菜单底下还挂着别的菜单吗。
     *
     * @param id 菜单 id
     * @return true 表示有子菜单
     */
    public boolean hasChildren(Long id) {
        Long count = sysMenuMapper.selectCount(
                new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        return count != null && count > 0;
    }

    /**
     * 【新增菜单】
     * 做什么：存一条菜单记录，并记录创建/更新时间。
     *
     * @param req 新增菜单的表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void create(MenuSaveRequest req) {
        SysMenu menu = new SysMenu();
        // parentId 为空时当成顶级（0）
        menu.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        menu.setMenuName(req.getMenuName());
        menu.setMenuType(req.getMenuType());
        menu.setPath(req.getPath());
        menu.setIcon(req.getIcon());
        menu.setPerms(req.getPerms());
        menu.setSort(req.getSort());
        menu.setStatus(req.getStatus());
        LocalDateTime now = LocalDateTime.now();
        menu.setCreateTime(now);
        menu.setUpdateTime(now);
        sysMenuMapper.insert(menu);
    }

    /**
     * 【修改菜单】
     * 做什么：更新菜单的各个字段。
     *
     * @param id  菜单 id
     * @param req 表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, MenuSaveRequest req) {
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(404, "菜单不存在");
        }
        menu.setParentId(req.getParentId() == null ? 0L : req.getParentId());
        menu.setMenuName(req.getMenuName());
        menu.setMenuType(req.getMenuType());
        menu.setPath(req.getPath());
        menu.setIcon(req.getIcon());
        menu.setPerms(req.getPerms());
        menu.setSort(req.getSort());
        menu.setStatus(req.getStatus());
        menu.setUpdateTime(LocalDateTime.now());
        sysMenuMapper.updateById(menu);
    }

    /**
     * 【删除菜单】
     * 做什么：先确认没有子菜单，再删掉菜单，并清理角色对它的授权记录。
     *
     * 为什么要检查子菜单？
     * 因为菜单是一棵树：删掉父节点但不删子节点，子节点就会变成"孤儿"——
     * parent_id 指向一个已经不存在的菜单，它在树上就再也显示不出来了。
     * 所以要么先删子菜单再删父菜单，要么干脆不允许删有子菜单的节点。
     *
     * 为什么要清理 sys_role_menu？
     * 因为角色的权限来自这张关联表。菜单没了但授权记录还在，
     * 统计权限时就会查到一条指向"不存在菜单"的记录，属于脏数据。
     *
     * @param id 菜单 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (hasChildren(id)) {
            throw new BusinessException(400, "存在子菜单，无法删除");
        }
        // 清理角色对这个菜单的授权
        sysRoleMenuMapper.delete(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
        // sys_menu 没有 @TableLogic，这里是真删除
        sysMenuMapper.deleteById(id);
    }

    /**
     * 【实体转 VO（菜单）】
     *
     * @param menu 菜单实体
     * @return 菜单 VO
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
