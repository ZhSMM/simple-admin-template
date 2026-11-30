package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.admin.common.BusinessException;
import com.example.admin.common.PageResult;
import com.example.admin.config.UserContext;
import com.example.admin.dto.UserSaveRequest;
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
import com.example.admin.security.LoginUser;
import com.example.admin.vo.RoleVO;
import com.example.admin.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 【文件职责】
 * 用户管理业务：分页查用户、新增/修改/删除用户、查用户的角色，
 * 以及最关键的 loadLoginUser —— 把"这个用户是谁、有什么角色、有什么权限"打包成一个对象。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（/api/system/users/**）和 AuthService，
 * 下游是 5 个 Mapper：用户表、用户-角色表、角色表、角色-菜单表、菜单表。
 *
 * 【初学者先看这里】
 * 1. 本项目权限模型是"用户 → 角色 → 菜单权限"两跳：
 *    sys_user_role 表记录"谁有哪些角色"，sys_role_menu 表记录"角色有哪些菜单"。
 * 2. 这两张"桥表"**没有 @TableLogic 注解**，所以 delete() 是真删除，
 *    可以放心用 `delete(new LambdaQueryWrapper<>().eq(...))`。
 * 3. sys_user / sys_role 有 @TableLogic，删除是"逻辑删除"（把 deleted 改成 1），
 *    MyBatis-Plus 会自动帮我们加 `WHERE deleted = 0`，**不要自己再写这个条件**。
 * 4. 为什么 Service 里到处是"先查后写"？
 *    因为业务规则（用户名不能重复、不能删自己、角色下有人不能删）必须写在业务层，
 *    数据库层面做不了（比如逻辑删除下唯一索引会失效）。
 */
@Service
public class SysUserService {

    /** 时间格式化器：把 LocalDateTime 转成 "2026-01-01 10:00:00" 这种前端好显示的字符串 */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 密码最少位数 */
    private static final int MIN_PASSWORD_LENGTH = 6;

    /** 用户表 Mapper */
    private final SysUserMapper sysUserMapper;
    /** 用户-角色关联表 Mapper */
    private final SysUserRoleMapper sysUserRoleMapper;
    /** 角色表 Mapper */
    private final SysRoleMapper sysRoleMapper;
    /** 角色-菜单关联表 Mapper */
    private final SysRoleMenuMapper sysRoleMenuMapper;
    /** 菜单表 Mapper */
    private final SysMenuMapper sysMenuMapper;
    /** 密码编码器：加密和校验密码 */
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 【构造器注入】把 5 个 Mapper + 密码编码器交给 Spring 自动装配。
     *
     * @param sysUserMapper     用户表 Mapper
     * @param sysUserRoleMapper 用户-角色关联表 Mapper
     * @param sysRoleMapper     角色表 Mapper
     * @param sysRoleMenuMapper 角色-菜单关联表 Mapper
     * @param sysMenuMapper     菜单表 Mapper
     * @param passwordEncoder   密码编码器
     */
    @Autowired
    public SysUserService(SysUserMapper sysUserMapper,
                          SysUserRoleMapper sysUserRoleMapper,
                          SysRoleMapper sysRoleMapper,
                          SysRoleMenuMapper sysRoleMenuMapper,
                          SysMenuMapper sysMenuMapper,
                          BCryptPasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.passwordEncoder = passwordEncoder;
    }

    /* ==========================================================
     * 一、查询
     * ========================================================== */

    /**
     * 【分页查询用户】
     * 做什么：按用户名/昵称模糊查、状态精确查，按创建时间倒序分页返回。
     *
     * 为什么这么设计？
     * 1. LambdaQueryWrapper 里的第一个参数是"条件成立时才加这个条件"，
     *    所以用户名为空时整条 like 都不会拼进 SQL，**不用自己写 if 判断**。
     * 2. 用 `like` 而不是 `eq` 是因为用户名要"包含"匹配；
     *    状态用 `eq` 因为它只有 1 和 0 两个取值，精确匹配更准（还能走索引）。
     * 3. 排序用 orderByDesc(创建时间)：最新的用户排在最前面，符合使用习惯。
     *
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页条数
     * @param username 用户名，模糊匹配（可为空）
     * @param nickname 昵称，模糊匹配（可为空）
     * @param status   状态：1 正常 0 停用（可为空表示不限）
     * @return 分页结果，每条记录已转成 UserVO（带角色信息）
     */
    public PageResult<UserVO> page(long pageNum, long pageSize, String username, String nickname, Integer status) {
        // new Page<>(当前页, 每页条数) —— 分页插件靠它拼 limit 语句
        Page<SysUser> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .like(StringUtils.hasText(username), SysUser::getUsername, username)
                .like(StringUtils.hasText(nickname), SysUser::getNickname, nickname)
                .eq(status != null, SysUser::getStatus, status)
                .orderByDesc(SysUser::getCreateTime);

        // selectPage 会自动执行 count 查询 + 分页查询，并把结果塞回 page 对象
        sysUserMapper.selectPage(page, wrapper);

        // 把实体转成前端要的 VO，并补上角色 id / 角色名
        List<UserVO> voList = toUserVOList(page.getRecords());

        // PageResult 是前端约定的分页结构（records/total/current/size/pages）
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 【查询用户详情】
     * 做什么：按 id 查一个用户，返回带角色信息的 UserVO。
     *
     * 为什么查不到要抛异常？
     * 因为"查一个不存在的 id"是客户端的请求错误，应该明确回 404，
     * 而不是返回一堆 null 字段让前端自己猜。
     *
     * @param id 用户 id
     * @return 用户详情
     */
    public UserVO getById(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        UserVO vo = toUserVO(user);
        vo.setRoleIds(roleIdsOfUser(id));
        vo.setRoleNames(loadRoleNames(List.of(id)));
        return vo;
    }

    /**
     * 【角色下拉选项】
     * 做什么：返回所有角色的 id + 名称 + 编码，给"新增/编辑用户"弹窗里的角色多选框用。
     *
     * 为什么单独做一个接口而不是让前端从角色列表接口拿？
     * 因为用户列表是分页的，只有一页角色，角色多的时候会被分页截断，
     * 导致下拉框里的角色不完整。这里返回**全量**角色，保证下拉框不缺项。
     *
     * @return 角色列表
     */
    public List<RoleVO> roleOptions() {
        List<SysRole> roles = sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
        List<RoleVO> list = new ArrayList<>();
        for (SysRole role : roles) {
            RoleVO vo = new RoleVO();
            vo.setId(role.getId());
            vo.setRoleName(role.getRoleName());
            vo.setRoleCode(role.getRoleCode());
            vo.setStatus(role.getStatus());
            vo.setRemark(role.getRemark());
            vo.setCreateTime(formatTime(role.getCreateTime()));
            list.add(vo);
        }
        return list;
    }

    /**
     * 【加载登录用户（权限汇总）】
     * 做什么：查用户 → 查他的角色 → 查角色的菜单 → 汇总出权限码，装进 LoginUser 返回。
     *
     * 为什么这个方法这么重要？
     * 它是整个权限体系的**数据出口**：拦截器（AuthInterceptor）拿到 Token 里的 userId 后，
     * 就是调用它，把 roles / permissions 放进 ThreadLocal（UserContext），
     * 后面的权限切面（PermissionAspect）再从这里取数据做判断。
     *
     * 为什么用户不存在时返回 null 而不是抛异常？
     * 因为调用方是拦截器：Token 合法但用户被删了，属于"登录态失效"，
     * 由拦截器统一转成 401 更合适；这里只负责"查数据"，不做 HTTP 语义判断。
     *
     * @param userId 用户 id
     * @return 登录用户对象（含角色编码集合、权限码集合）；用户不存在返回 null
     */
    public LoginUser loadLoginUser(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        // 用户不存在 **或者 已被停用**，都当作"登录态失效"
        //
        // 【为什么停用也要在这里拦】
        //   登录接口（AuthService.login）本来就会拒绝停用账号，
        //   但如果只在登录时校验，管理员停用某个账号后，
        //   对方手里那张还没过期的 Token 还能继续用满 12 小时！
        //   所以每次请求都要重新确认这个账号还是启用状态——
        //   这正是"停用"这个功能在权限系统里必须有后端兜底的原因。
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            return null;
        }

        // ---- 第 1 跳：用户 → 角色 ----
        List<Long> roleIds = roleIdsOfUser(userId);
        Set<String> roles = new LinkedHashSet<>();
        List<Long> menuIds = new ArrayList<>();
        if (!roleIds.isEmpty()) {
            // in(...) 是一次性查多个 id，避免在循环里一条条查（那是 N+1 次数据库往返）
            List<SysRole> roleList = sysRoleMapper.selectList(
                    new LambdaQueryWrapper<SysRole>().in(SysRole::getId, roleIds));
            for (SysRole role : roleList) {
                // 角色编码（role_code）才是程序判断用的，角色名是给人看的
                roles.add(role.getRoleCode());
            }
            // ---- 第 2 跳：角色 → 菜单 ----
            List<SysRoleMenu> roleMenus = sysRoleMenuMapper.selectList(
                    new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds));
            for (SysRoleMenu roleMenu : roleMenus) {
                menuIds.add(roleMenu.getMenuId());
            }
        }

        // 菜单 → 权限码
        Set<String> permissions = new LinkedHashSet<>();
        if (!menuIds.isEmpty()) {
            List<SysMenu> menus = sysMenuMapper.selectList(
                    new LambdaQueryWrapper<SysMenu>().in(SysMenu::getId, menuIds));
            for (SysMenu menu : menus) {
                // 目录（M）的 perms 可能是空的，过滤掉空串和 null
                String perms = menu.getPerms();
                if (perms != null && !perms.isEmpty()) {
                    permissions.add(perms);
                }
            }
        }

        LoginUser loginUser = new LoginUser();
        loginUser.setId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        for (String role : roles) {
            loginUser.addRole(role);
        }
        for (String permission : permissions) {
            loginUser.addPermission(permission);
        }
        return loginUser;
    }

    /**
     * 【批量查角色名】
     * 做什么：给一批用户 id，返回这些用户所有角色名拼成的字符串，例如 "编辑,访客"。
     *
     * 为什么用逗号拼成字符串而不是返回数组？
     * 因为前端表格里只显示一行，逗号串直接显示最省事；
     * 需要按用户区分角色时，请用 getById / page 返回的 roleIds。
     *
     * 为什么先去重（LinkedHashSet）？
     * 同一个角色名出现两次（比如两个用户都是"编辑"）显示成"编辑,编辑"很难看，
     * 而且去重后还能保持原有顺序。
     *
     * @param userIds 用户 id 列表
     * @return 逗号分隔的角色名，例如 "编辑,访客"
     */
    public String loadRoleNames(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return "";
        }
        Map<Long, List<String>> nameMap = roleNamesByUserId(userIds);
        // 按 userIds 的顺序遍历，保证输出顺序稳定（不依赖 HashMap 的遍历顺序）
        Set<String> distinctNames = new LinkedHashSet<>();
        for (Long userId : userIds) {
            List<String> names = nameMap.get(userId);
            if (names != null) {
                distinctNames.addAll(names);
            }
        }
        return String.join(",", distinctNames);
    }

    /**
     * 【用户名是否已存在】
     * 做什么：查一下有没有人叫这个名字。
     *
     * 为什么不用数据库唯一索引？
     * 因为用户表是逻辑删除：删掉一个叫 tom 的用户后还想再建一个 tom，
     * 唯一索引会一直报错（因为那条 deleted=1 的记录还在）。所以在 Service 层查重更灵活。
     *
     * @param username 用户名
     * @return true 表示已存在
     */
    public boolean existsByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return false;
        }
        Long count = sysUserMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        return count != null && count > 0;
    }

    /* ==========================================================
     * 二、新增 / 修改 / 删除
     * ========================================================== */

    /**
     * 【新增用户】
     * 做什么：校验用户名唯一 + 密码长度 → 加密密码 → 存用户 → 存"用户-角色"关联记录。
     *
     * 为什么这么设计？
     * 1. 密码**绝对不能明文存库**，要用 passwordEncoder.encode() 做 BCrypt 加密。
     *    BCrypt 自带随机盐，同一个密码每次加密结果都不一样，这样即使数据库泄露，
     *    攻击者也没法用"密码相同 → 哈希相同"的规律批量破解。
     * 2. 插入用户和插入角色关联是两步，必须放在同一个事务里：
     *    否则第二步失败会留下"有用户但没有任何角色"的脏数据。
     *    @Transactional 就是干这件事的：中间任何一步抛异常，前面几步全部回滚。
     * 3. 用户名查重和密码长度检查都放在最前面，**先校验后写库**，
     *    避免脏数据进数据库后再回滚。
     *
     * @param req 新增用户的表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void create(UserSaveRequest req) {
        // 规则 1：用户名不能重复
        if (existsByUsername(req.getUsername())) {
            throw new BusinessException(400, "用户名已存在");
        }

        // 规则 2：密码不能为空且至少 6 位
        String rawPassword = req.getPassword();
        if (!StringUtils.hasText(rawPassword) || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException(400, "密码长度不能少于 6 位");
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        // 存进数据库的是加密后的哈希，不是明文
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(req.getNickname());
        user.setEmail(req.getEmail());
        user.setStatus(req.getStatus());
        user.setRemark(req.getRemark());
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);

        // insert 之后，MyBatis-Plus 会把数据库生成的主键**回填**到 user.getId() 上
        sysUserMapper.insert(user);

        // 再存"这个用户有哪些角色"
        saveUserRoles(user.getId(), req.getRoleIds());
    }

    /**
     * 【修改用户】
     * 做什么：改昵称/邮箱/状态/备注，密码非空才重置，并重建角色关联。
     *
     * 为什么密码为空时不改密码？
     * 因为前端编辑表单里密码框是留空的（表示"不修改密码"）。
     * 如果把空字符串当成"新密码"存进去，用户就再也登不进系统了。
     *
     * 为什么不允许停用自己？
     * 因为如果把当前登录的账号停用，保存的瞬间这个用户的权限就失效了，
     * 用户会被自己踢出系统，体验非常莫名其妙。删除自己同理。
     *
     * 为什么角色关联是"先删后插"而不是"对比差异再更新"？
     * 因为角色只有几个，先删后插代码简单又不容易漏；
     * 而且这两张关联表没有逻辑删除，删了就是真删，不会留垃圾数据。
     *
     * @param id  要修改的用户 id
     * @param req 表单数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, UserSaveRequest req) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }

        // 规则：不能把当前登录的自己停用
        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null && currentUserId.equals(id)
                && req.getStatus() != null && req.getStatus() == 0) {
            throw new BusinessException(400, "不能停用当前登录的账号");
        }

        user.setNickname(req.getNickname());
        user.setEmail(req.getEmail());
        user.setStatus(req.getStatus());
        user.setRemark(req.getRemark());
        user.setUpdateTime(LocalDateTime.now());

        // 密码非空才重置（空串 = 不改密码）
        String rawPassword = req.getPassword();
        if (StringUtils.hasText(rawPassword)) {
            if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
                throw new BusinessException(400, "密码长度不能少于 6 位");
            }
            user.setPassword(passwordEncoder.encode(rawPassword));
        }

        // 注意：用户名**不允许修改**（登录账号一旦被引用就不该随便改）
        sysUserMapper.updateById(user);

        // 重建角色关联：先删掉这个用户原有的全部角色，再插入新的
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        saveUserRoles(id, req.getRoleIds());
    }

    /**
     * 【删除用户】
     * 做什么：删掉这个用户，同时删掉他的角色关联记录。
     *
     * 为什么删用户还要删关联记录？
     * 因为 sys_user_role 里会残留"指向已删除用户的行"，将来查"某角色下有哪些用户"会查到幽灵数据。
     *
     * @param id 用户 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        // 规则：不能删除当前登录的自己
        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null && currentUserId.equals(id)) {
            throw new BusinessException(400, "不能删除当前登录的账号");
        }

        // 关联表没有逻辑删除，这里是真删除
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));

        // 用户表有 @TableLogic，deleteById 会自动变成 UPDATE ... SET deleted = 1
        sysUserMapper.deleteById(id);
    }

    /**
     * 【批量删除用户】
     * 做什么：一次删多个用户（先删关联，再删用户）。
     *
     * 为什么要单独做"是不是包含自己"的检查？
     * 因为 delete() 里的检查只对单个 id 生效，批量接口传进来一组 id 时必须再查一次。
     *
     * @param ids 用户 id 列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        Long currentUserId = UserContext.getUserId();
        if (currentUserId != null && ids.contains(currentUserId)) {
            throw new BusinessException(400, "不能删除当前登录的账号");
        }

        // in(...) 一次删掉这批用户的所有角色关联
        sysUserRoleMapper.delete(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, ids));
        // deleteByIds 批量逻辑删除这批用户
        // （MyBatis-Plus 3.5.7 起把旧名 deleteBatchIds 标记为过时了，新名字叫 deleteByIds，
        //   两者完全等价：旧方法内部就是直接调用的新方法）
        sysUserMapper.deleteByIds(ids);
    }

    /* ==========================================================
     * 三、内部私有辅助方法
     * ========================================================== */

    /**
     * 【保存用户的角色关联】
     * 做什么：把 userId 和每个 roleId 组成一行，插进 sys_user_role 表。
     *
     * 为什么是一条一条 insert，而不是批量插入？
     * 因为 Mapper 只继承了 BaseMapper，它没有批量插入的方法；
     * 而且角色本来就只有几个，循环插入完全够用。
     *
     * @param userId  用户 id
     * @param roleIds 角色 id 列表（可为空）
     */
    private void saveUserRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        for (Long roleId : roleIds) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            sysUserRoleMapper.insert(userRole);
        }
    }

    /**
     * 【查某个用户的角色 id 列表】
     *
     * @param userId 用户 id
     * @return 角色 id 列表（可能为空列表，不会是 null）
     */
    private List<Long> roleIdsOfUser(Long userId) {
        List<SysUserRole> list = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        List<Long> roleIds = new ArrayList<>();
        for (SysUserRole userRole : list) {
            roleIds.add(userRole.getRoleId());
        }
        return roleIds;
    }

    /**
     * 【批量查"用户 id → 角色 id 列表"的映射】
     *
     * 为什么用 Map 而不是每个用户查一次？
     * 因为列表页可能有 10 个用户，逐个查就是 10 次数据库往返（叫 N+1 问题）。
     * 一次 in 查询把所有关联查出来再在内存里分组，数据库只往返 1 次。
     *
     * @param userIds 用户 id 列表
     * @return key=用户 id，value=该用户的角色 id 列表
     */
    private Map<Long, List<Long>> roleIdsByUserId(Collection<Long> userIds) {
        Map<Long, List<Long>> result = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return result;
        }
        List<SysUserRole> list = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds));
        for (SysUserRole userRole : list) {
            // computeIfAbsent：如果这个 key 还没有值，就先建一个空 List 放进去
            result.computeIfAbsent(userRole.getUserId(), key -> new ArrayList<>())
                    .add(userRole.getRoleId());
        }
        return result;
    }

    /**
     * 【批量查"用户 id → 角色名列表"的映射】
     *
     * @param userIds 用户 id 列表
     * @return key=用户 id，value=该用户的角色名列表
     */
    private Map<Long, List<String>> roleNamesByUserId(Collection<Long> userIds) {
        Map<Long, List<String>> result = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return result;
        }
        // 先拿到 userId → roleId 的关系
        Map<Long, List<Long>> roleIdMap = roleIdsByUserId(userIds);
        if (roleIdMap.isEmpty()) {
            return result;
        }
        // 把所有角色 id 收集起来，一次性把角色表查出来
        Set<Long> allRoleIds = new LinkedHashSet<>();
        for (List<Long> roleIds : roleIdMap.values()) {
            allRoleIds.addAll(roleIds);
        }
        List<SysRole> roles = sysRoleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().in(SysRole::getId, allRoleIds));
        Map<Long, String> roleNameById = new HashMap<>();
        for (SysRole role : roles) {
            roleNameById.put(role.getId(), role.getRoleName());
        }
        // 再把 roleId 翻译成 roleName
        for (Map.Entry<Long, List<Long>> entry : roleIdMap.entrySet()) {
            List<String> names = new ArrayList<>();
            for (Long roleId : entry.getValue()) {
                String roleName = roleNameById.get(roleId);
                if (roleName != null) {
                    names.add(roleName);
                }
            }
            result.put(entry.getKey(), names);
        }
        return result;
    }

    /**
     * 【实体转 VO（单个）】
     * 做什么：把数据库实体 SysUser 转成前端要的 UserVO（字段名不同、时间格式不同）。
     *
     * 为什么要转一层 VO？
     * 因为实体里的 password（密码哈希）**绝不能**返回给前端。
     * 转成 VO 就等于一份"对外说明书"：只写清楚前端需要看的字段。
     *
     * @param user 用户实体
     * @return 用户 VO
     */
    private UserVO toUserVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setEmail(user.getEmail());
        vo.setStatus(user.getStatus());
        vo.setRemark(user.getRemark());
        vo.setCreateTime(formatTime(user.getCreateTime()));
        return vo;
    }

    /**
     * 【实体转 VO（批量，补角色）】
     *
     * @param users 用户实体列表
     * @return 用户 VO 列表
     */
    private List<UserVO> toUserVOList(List<SysUser> users) {
        List<UserVO> voList = new ArrayList<>();
        if (users == null || users.isEmpty()) {
            return voList;
        }
        List<Long> userIds = new ArrayList<>();
        for (SysUser user : users) {
            userIds.add(user.getId());
        }
        Map<Long, List<Long>> roleIdMap = roleIdsByUserId(userIds);
        Map<Long, List<String>> roleNameMap = roleNamesByUserId(userIds);

        for (SysUser user : users) {
            UserVO vo = toUserVO(user);
            List<Long> roleIds = roleIdMap.get(user.getId());
            vo.setRoleIds(roleIds == null ? new ArrayList<>() : roleIds);
            List<String> roleNames = roleNameMap.get(user.getId());
            vo.setRoleNames(roleNames == null ? "" : String.join(",", roleNames));
            voList.add(vo);
        }
        return voList;
    }

    /**
     * 【时间格式化】
     * 做什么：把 LocalDateTime 转成 "2026-01-01 10:00:00" 字符串。
     *
     * 为什么不用 LocalDateTime 直接返回？
     * 因为 LocalDateTime 序列化成 JSON 会变成数组 ["2026","01","01","10","00","00"]，
     * 前端拿到还要自己拼，很麻烦。统一格式化成字符串最省事。
     *
     * @param time 时间
     * @return 格式化后的字符串；时间为 null 时返回 null
     */
    private String formatTime(LocalDateTime time) {
        return time == null ? null : time.format(TIME_FORMATTER);
    }
}
