package com.example.admin.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 【文件职责】应用启动时把初始数据灌进数据库：3 个角色、3 个账号、整棵菜单权限树、
 *              角色-菜单 / 用户-角色 两张关联表、3 条示例商品
 * 【在架构中的位置】config 包下的"启动期组件"，实现 Spring Boot 的 ApplicationRunner 接口；
 *                容器启动完成、schema.sql 把表建好之后，Spring 会自动调用一次 run() 方法
 * 【初学者先看这里】本类不对外提供任何接口，只在启动时跑一次。
 *                "幂等"= 反复启动不会插出重复数据，所以每插一条之前都先查"是不是已经有了"
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    /** 初始账号的统一密码（教学项目固定 123456，方便记） */
    private static final String DEFAULT_PASSWORD = "123456";

    /**
     * 菜单种子数据。
     *
     * 【key / parentKey 是什么】
     *   key 是我们给菜单起的"内部代号"（程序里用），parentKey 指向父菜单的代号。
     *   用代号而不是直接写 id，是因为插入时数据库的自增 id 是自动生成的，
     *   插入父菜单后要先拿到它的 id，才能插入子菜单——这正是"用变量表达层级"的意思。
     *
     * 【顺序很重要】
     *   下面这份清单是"父在前、子在后"的顺序，照着这个顺序插入就不会出现找不到父级的情况。
     */
    private static final List<MenuSeed> MENU_SEEDS = List.of(
            // 一级目录
            new MenuSeed("sysDir", null, "系统管理", "M", "/system", "Setting", null, 1),
            // 用户管理 + 它的三个按钮
            new MenuSeed("userMenu", "sysDir", "用户管理", "C", "/system/user", "User", "system:user:list", 1),
            new MenuSeed("userAdd", "userMenu", "新增用户", "F", null, null, "system:user:add", 1),
            new MenuSeed("userEdit", "userMenu", "修改用户", "F", null, null, "system:user:edit", 2),
            new MenuSeed("userRemove", "userMenu", "删除用户", "F", null, null, "system:user:remove", 3),
            // 角色管理 + 它的四个按钮
            new MenuSeed("roleMenu", "sysDir", "角色管理", "C", "/system/role", "UserFilled", "system:role:list", 2),
            new MenuSeed("roleAdd", "roleMenu", "新增角色", "F", null, null, "system:role:add", 1),
            new MenuSeed("roleEdit", "roleMenu", "修改角色", "F", null, null, "system:role:edit", 2),
            new MenuSeed("roleRemove", "roleMenu", "删除角色", "F", null, null, "system:role:remove", 3),
            new MenuSeed("roleAssign", "roleMenu", "分配权限", "F", null, null, "system:role:assign", 4),
            // 菜单管理 + 它的三个按钮
            new MenuSeed("menuMenu", "sysDir", "菜单管理", "C", "/system/menu", "Menu", "system:menu:list", 3),
            new MenuSeed("menuAdd", "menuMenu", "新增菜单", "F", null, null, "system:menu:add", 1),
            new MenuSeed("menuEdit", "menuMenu", "修改菜单", "F", null, null, "system:menu:edit", 2),
            new MenuSeed("menuRemove", "menuMenu", "删除菜单", "F", null, null, "system:menu:remove", 3),
            // 示例模块
            new MenuSeed("demoDir", null, "示例模块", "M", "/demo", "Box", null, 2),
            new MenuSeed("productMenu", "demoDir", "商品管理", "C", "/demo/product", "Goods", "demo:product:list", 1),
            new MenuSeed("productAdd", "productMenu", "新增商品", "F", null, null, "demo:product:add", 1),
            new MenuSeed("productEdit", "productMenu", "修改商品", "F", null, null, "demo:product:edit", 2),
            new MenuSeed("productRemove", "productMenu", "删除商品", "F", null, null, "demo:product:remove", 3)
    );

    /** 角色种子数据：roleCode 是给程序看的（判断超级管理员用它），roleName 是给人看的 */
    private static final List<RoleSeed> ROLE_SEEDS = List.of(
            new RoleSeed("超级管理员", "admin", "拥有全部权限"),
            new RoleSeed("编辑", "editor", "只能查看、新增、编辑商品"),
            new RoleSeed("访客", "guest", "只能查看商品")
    );

    /** 用户种子数据：roleCode 表示这个账号绑定哪个角色 */
    private static final List<UserSeed> USER_SEEDS = List.of(
            new UserSeed("admin", "超级管理员", "admin@example.com", "内置账号", "admin"),
            new UserSeed("editor", "编辑员", "editor@example.com", "内置账号", "editor"),
            new UserSeed("guest", "访客", "guest@example.com", "内置账号", "guest")
    );

    /** 商品示例数据：金额用 BigDecimal，避免浮点误差（0.1 + 0.2 ≠ 0.3 的老问题） */
    private static final List<ProductSeed> PRODUCT_SEEDS = List.of(
            new ProductSeed("机械键盘", "外设", new BigDecimal("299.00"), 50, "示例数据"),
            new ProductSeed("人体工学椅", "家具", new BigDecimal("899.00"), 20, "示例数据"),
            new ProductSeed("Vue 入门手册", "图书", new BigDecimal("79.00"), 100, "示例数据")
    );

    /** 数据源：由 Spring Boot 自动配置好（H2 或 MySQL 都行），本类只管用它拿连接 */
    private final DataSource dataSource;

    /** 密码加密器：由别人在配置类里以 @Bean 的方式提供，本类直接注入使用 */
    private final BCryptPasswordEncoder passwordEncoder;

    public DataInitializer(DataSource dataSource, BCryptPasswordEncoder passwordEncoder) {
        this.dataSource = dataSource;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 启动时执行初始化
     *
     * 【做什么】
     *   按"菜单 → 角色 → 用户 → 角色授权 → 用户绑定角色 → 示例商品"的顺序灌数据，
     *   顺序不能乱：后面要用的 id 都是前面刚生成的。
     *
     * 【为什么用 Java 代码而不是 data.sql 脚本】
     *   菜单、角色、用户之间是层层关联的。用 SQL 脚本插，得靠子查询反查 id
     *   （INSERT ... SELECT id FROM sys_menu WHERE ...），写出来又长又难懂；
     *   用 Java 可以把层级关系放进"变量"里：插完父级拿到 id，再拿这个 id 去插子级，一眼看懂。
     *   而且 Java 天生方便做"已存在就跳过"，重复启动不会灌进重复数据。
     *
     * 【为什么整体包一层 try/catch】
     *   初始化失败不应该让整个应用起不来（比如建表脚本还没写好），
     *   把错误打进日志，开发者一看控制台就知道哪一步没插成功。
     */
    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection()) {
            Map<String, Long> menuIds = initMenus(conn);
            Map<String, Long> roleIds = initRoles(conn);
            Map<String, Long> userIds = initUsers(conn);
            initRoleMenus(conn, roleIds, menuIds);
            initUserRoles(conn, userIds, roleIds);
            initProducts(conn);
            log.info("初始数据准备完毕，可以登录了：初始密码统一为 {}", DEFAULT_PASSWORD);
        } catch (SQLException e) {
            log.error("初始数据灌入失败，请确认建表脚本 schema.sql 已执行", e);
        }
    }

    /**
     * 初始化菜单表（同时返回"代号 → 菜单 id"的映射，后面授权要用）
     *
     * 【幂等怎么做】
     *   先看 sys_menu 表是不是空的：非空就说明以前初始化过了，直接跳过插入，
     *   但仍然要把已有菜单的 id 查出来——角色授权时还要用这些 id。
     */
    private Map<String, Long> initMenus(Connection conn) throws SQLException {
        Map<String, Long> menuIds = new LinkedHashMap<>();
        long existing = queryCount(conn, "SELECT COUNT(*) FROM sys_menu");

        if (existing > 0) {
            log.info("sys_menu 已有 {} 条数据，跳过菜单初始化", existing);
            for (MenuSeed seed : MENU_SEEDS) {
                Long id = findMenuId(conn, seed);
                if (id != null) {
                    menuIds.put(seed.key(), id);
                }
            }
            return menuIds;
        }

        for (MenuSeed seed : MENU_SEEDS) {
            // 父菜单还没插（比如父级被跳过）就退回 0，表示"顶级菜单"
            long parentId = seed.parentKey() == null ? 0L : menuIds.getOrDefault(seed.parentKey(), 0L);
            long id = insertMenu(conn, seed, parentId);
            menuIds.put(seed.key(), id);
            log.debug("插入菜单：{}（id={}，父 id={}）", seed.menuName(), id, parentId);
        }
        log.info("菜单初始化完成，共 {} 条", menuIds.size());
        return menuIds;
    }

    /**
     * 初始化角色表（返回"角色编码 → 角色 id"的映射）
     *
     * 【幂等怎么做】
     *   以 role_code='admin' 为"探针"：查到了说明角色已经初始化过，整批跳过。
     *   用角色编码而不是角色名当探针，是因为编码才是程序判断用的字段。
     */
    private Map<String, Long> initRoles(Connection conn) throws SQLException {
        Map<String, Long> roleIds = new LinkedHashMap<>();
        Long existing = findId(conn, "SELECT id FROM sys_role WHERE role_code = ?", "admin");

        if (existing != null) {
            log.info("sys_role 已有角色数据，跳过角色初始化");
            for (RoleSeed seed : ROLE_SEEDS) {
                Long id = findId(conn, "SELECT id FROM sys_role WHERE role_code = ?", seed.roleCode());
                if (id != null) {
                    roleIds.put(seed.roleCode(), id);
                }
            }
            return roleIds;
        }

        for (RoleSeed seed : ROLE_SEEDS) {
            long id = insertRole(conn, seed);
            roleIds.put(seed.roleCode(), id);
        }
        log.info("角色初始化完成，共 {} 个", roleIds.size());
        return roleIds;
    }

    /**
     * 初始化用户表（返回"用户名 → 用户 id"的映射）
     *
     * 【为什么要用 BCrypt 加密】
     *   数据库里绝不能存明文密码。BCrypt 是"单向哈希"：算不出原文，但能用
     *   matches(明文, 哈希) 判断密码对不对。每次加密结果都不同（随机盐），
     *   所以同一个密码在库里长得也不一样，这是正常的。
     */
    private Map<String, Long> initUsers(Connection conn) throws SQLException {
        Map<String, Long> userIds = new LinkedHashMap<>();
        Long existing = findId(conn, "SELECT id FROM sys_user WHERE username = ?", "admin");

        if (existing != null) {
            log.info("sys_user 已有账号数据，跳过用户初始化");
            for (UserSeed seed : USER_SEEDS) {
                Long id = findId(conn, "SELECT id FROM sys_user WHERE username = ?", seed.username());
                if (id != null) {
                    // 【内置账号被误删后自动恢复】
                    //   上面的 SQL 是原始 SQL，看得到"已经被逻辑删除"（deleted=1）的行。
                    //   如果只判断"用户名存不存在"，学习者删掉 editor 之后，
                    //   这个账号就再也回不来了（除非删掉整个数据库重来）。
                    //   所以这里再查一次 deleted 标记：如果是 1，就把它"复活"，
                    //   并把状态恢复成正常 —— 保证三个内置账号永远可用。
                    restoreSeedUserIfDeleted(conn, id);
                    userIds.put(seed.username(), id);
                }
            }
            return userIds;
        }

        // 三个账号密码都一样，但每次加密结果不同，所以在这里统一算一次即可
        String encoded = passwordEncoder.encode(DEFAULT_PASSWORD);
        for (UserSeed seed : USER_SEEDS) {
            long id = insertUser(conn, seed, encoded);
            userIds.put(seed.username(), id);
        }
        log.info("用户初始化完成，共 {} 个（密码均为 {}）", userIds.size(), DEFAULT_PASSWORD);
        return userIds;
    }

    /**
     * 如果内置账号被逻辑删除了，就把它恢复成可用状态
     *
     * @param conn  数据库连接
     * @param userId 用户 id
     */
    private void restoreSeedUserIfDeleted(Connection conn, Long userId) throws SQLException {
        if (exists(conn, "SELECT id FROM sys_user WHERE id = ? AND deleted = 1", userId)) {
            // 恢复：取消删除标记 + 状态改回正常
            execute(conn, "UPDATE sys_user SET deleted = 0, status = 1 WHERE id = ?", userId);
            log.info("内置账号已被删除，已自动恢复（id={}）", userId);
        }
    }

    /**
     * 初始化"角色-菜单"关联表，也就是给角色分配权限
     *
     * 【admin 为什么也写数据】
     *   代码里本来就对 role_code='admin' 特判直接放行，但数据层照样把全部菜单写进关联表，
     *   这样在"角色权限"页面里能看到完整的勾选状态，而不是一片空白。
     */
    private void initRoleMenus(Connection conn, Map<String, Long> roleIds, Map<String, Long> menuIds)
            throws SQLException {
        // 超级管理员：全部菜单
        Long adminRoleId = roleIds.get("admin");
        if (adminRoleId != null) {
            for (Long menuId : menuIds.values()) {
                insertRoleMenuIfAbsent(conn, adminRoleId, menuId);
            }
        }

        // 编辑：商品管理 + 新增商品 + 修改商品（不能删除）
        Long editorRoleId = roleIds.get("editor");
        if (editorRoleId != null) {
            grant(conn, editorRoleId, menuIds, "productMenu", "productAdd", "productEdit");
        }

        // 访客：只能看商品
        Long guestRoleId = roleIds.get("guest");
        if (guestRoleId != null) {
            grant(conn, guestRoleId, menuIds, "productMenu");
        }
        log.info("角色授权关系初始化完成");
    }

    /**
     * 给某个角色勾选指定的几个菜单
     *
     * 【为什么用 "key 列表" 而不是直接写 id】
     *   id 是插入时自动生成的，写死在代码里会随数据库变化而失效；
     *   用菜单代号，代码读起来也更直观："给 editor 勾上 productMenu、productAdd、productEdit"。
     */
    private void grant(Connection conn, Long roleId, Map<String, Long> menuIds, String... keys) throws SQLException {
        for (String key : keys) {
            Long menuId = menuIds.get(key);
            if (menuId != null) {
                insertRoleMenuIfAbsent(conn, roleId, menuId);
            }
        }
    }

    /**
     * 初始化"用户-角色"关联表
     *
     * 【这一步之后权限才算真正生效】
     *   完整链路是：用户 →(sys_user_role)→ 角色 →(sys_role_menu)→ 菜单权限码，
     *   登录时后端就是顺着这条链路把用户的权限码数组查出来给前端的。
     */
    private void initUserRoles(Connection conn, Map<String, Long> userIds, Map<String, Long> roleIds)
            throws SQLException {
        for (UserSeed seed : USER_SEEDS) {
            Long userId = userIds.get(seed.username());
            Long roleId = roleIds.get(seed.roleCode());
            if (userId != null && roleId != null) {
                insertUserRoleIfAbsent(conn, userId, roleId);
            }
        }
        log.info("用户-角色关联初始化完成");
    }

    /**
     * 初始化商品示例数据
     *
     * 【为什么示例数据放在初始化类里】
     *   前端商品页面一进来就有东西可看，不用自己造数据。
     */
    private void initProducts(Connection conn) throws SQLException {
        long existing = queryCount(conn, "SELECT COUNT(*) FROM biz_product");
        if (existing > 0) {
            log.info("biz_product 已有 {} 条数据，跳过商品初始化", existing);
            return;
        }
        for (ProductSeed seed : PRODUCT_SEEDS) {
            insertProduct(conn, seed);
        }
        log.info("示例商品初始化完成，共 {} 条", PRODUCT_SEEDS.size());
    }

    // ==================== 下面是具体的 SQL 与小工具方法 ====================

    /** 插入一条菜单，返回自增主键 */
    private long insertMenu(Connection conn, MenuSeed seed, long parentId) throws SQLException {
        String sql = "INSERT INTO sys_menu (parent_id, menu_name, menu_type, path, icon, perms, sort, status, create_time, update_time) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        return insertAndReturnId(conn, sql, parentId, seed.menuName(), seed.menuType(),
                seed.path(), seed.icon(), seed.perms(), seed.sort(), 1, now(), now());
    }

    /** 按权限码（或名称+类型）反查菜单 id：菜单已存在时用它拿到 id */
    private Long findMenuId(Connection conn, MenuSeed seed) throws SQLException {
        if (seed.perms() != null) {
            // 有权限码的菜单（菜单 / 按钮）用权限码定位，权限码是唯一的
            return findId(conn, "SELECT id FROM sys_menu WHERE perms = ? ORDER BY id LIMIT 1", seed.perms());
        }
        // 目录没有权限码，用"名称 + 类型"定位
        return findId(conn, "SELECT id FROM sys_menu WHERE menu_name = ? AND menu_type = ? ORDER BY id LIMIT 1",
                seed.menuName(), seed.menuType());
    }

    /** 插入一条角色，返回自增主键 */
    private long insertRole(Connection conn, RoleSeed seed) throws SQLException {
        String sql = "INSERT INTO sys_role (role_name, role_code, status, remark, create_time, update_time, deleted) "
                + "VALUES (?, ?, ?, ?, ?, ?, 0)";
        return insertAndReturnId(conn, sql, seed.roleName(), seed.roleCode(), 1, seed.remark(), now(), now());
    }

    /** 插入一个用户，返回自增主键 */
    private long insertUser(Connection conn, UserSeed seed, String encodedPassword) throws SQLException {
        String sql = "INSERT INTO sys_user (username, password, nickname, email, status, remark, create_time, update_time, deleted) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)";
        return insertAndReturnId(conn, sql, seed.username(), encodedPassword, seed.nickname(),
                seed.email(), 1, seed.remark(), now(), now());
    }

    /** 插入"用户-角色"关系，已存在则跳过（这张表是联合主键，插重了会直接报错） */
    private void insertUserRoleIfAbsent(Connection conn, long userId, long roleId) throws SQLException {
        if (!exists(conn, "SELECT COUNT(*) FROM sys_user_role WHERE user_id = ? AND role_id = ?", userId, roleId)) {
            execute(conn, "INSERT INTO sys_user_role (user_id, role_id) VALUES (?, ?)", userId, roleId);
        }
    }

    /** 插入"角色-菜单"关系，已存在则跳过 */
    private void insertRoleMenuIfAbsent(Connection conn, long roleId, long menuId) throws SQLException {
        if (!exists(conn, "SELECT COUNT(*) FROM sys_role_menu WHERE role_id = ? AND menu_id = ?", roleId, menuId)) {
            execute(conn, "INSERT INTO sys_role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
        }
    }

    /** 插入一条商品 */
    private void insertProduct(Connection conn, ProductSeed seed) throws SQLException {
        String sql = "INSERT INTO biz_product (name, category, price, stock, status, remark, create_time, update_time, deleted) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)";
        execute(conn, sql, seed.name(), seed.category(), seed.price(), seed.stock(), 1, seed.remark(), now(), now());
    }

    /** 查询一行记录的第一列（通常是 id），查不到返回 null */
    private Long findId(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    /** 查询符合条件的行数 */
    private long queryCount(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    /** 判断是否至少存在一条符合条件的记录 */
    private boolean exists(Connection conn, String sql, Object... params) throws SQLException {
        return queryCount(conn, sql, params) > 0;
    }

    /** 执行一条插入/更新语句，返回影响行数 */
    private int execute(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        }
    }

    /**
     * 执行插入并取回自增主键
     *
     * 【为什么要取主键】
     *   插入父菜单后，必须拿到它的 id，才能把子菜单的 parent_id 设成这个值。
     */
    private long insertAndReturnId(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("插入成功但没有取到自增主键：" + sql);
    }

    /** 给占位符绑值；null 要显式告诉驱动"这是空值"，不然不同驱动的处理方式不一样 */
    private void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value == null) {
                ps.setNull(i + 1, Types.VARCHAR);
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }

    /** 当前时间，数据库的 create_time / update_time 都用它 */
    private Timestamp now() {
        return Timestamp.valueOf(LocalDateTime.now());
    }

    // ==================== 下面是几份"种子数据"的定义 ====================

    /**
     * 一条待插入的菜单
     *
     * 【record 是什么】
     *   record 是 Java 16 以后自带的"不可变数据类"，写起来比一堆 getter/setter 短得多，
     *   很适合装这种"一组固定的数据"。
     */
    private record MenuSeed(String key, String parentKey, String menuName, String menuType,
                            String path, String icon, String perms, int sort) {
    }

    /** 一条待插入的角色 */
    private record RoleSeed(String roleName, String roleCode, String remark) {
    }

    /** 一条待插入的用户（roleCode 表示它要绑定的角色） */
    private record UserSeed(String username, String nickname, String email, String remark, String roleCode) {
    }

    /** 一条待插入的商品 */
    private record ProductSeed(String name, String category, BigDecimal price, int stock, String remark) {
    }
}
