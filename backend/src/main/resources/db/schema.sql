-- ============================================================================
-- 建表脚本（建表语句）
-- ----------------------------------------------------------------------------
-- 【零基础说明】这个文件会在应用启动时自动执行（application.yml 里的
--   spring.sql.init.mode=always 配置的），所以你不需要手动导入任何 SQL 文件。
--
-- 【为什么用 CREATE TABLE IF NOT EXISTS】
--   应用每次启动都会执行这个脚本，如果不加 IF NOT EXISTS，第二次启动就会报
--   "table already exists" 错误。加上它之后，重复启动是安全的。
--
-- 【兼容性说明】下面的写法同时兼容 H2（MODE=MySQL）和 MySQL 8：
--   * 不用 ENGINE=InnoDB DEFAULT CHARSET=utf8mb4（H2 不认识）
--   * 不用列级 COMMENT（H2 不认识）
--   * 时间统一用 DATETIME（不用 TIMESTAMP，避免时区歧义）
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 表 1/6：sys_user 用户表
--   存登录账号。一个用户可以属于多个角色（多对多关系由 sys_user_role 维护）。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(100) NOT NULL,
    nickname    VARCHAR(50)  DEFAULT NULL,
    email       VARCHAR(100) DEFAULT NULL,
    status      TINYINT      DEFAULT 1,
    remark      VARCHAR(255) DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    deleted     TINYINT      DEFAULT 0,
    PRIMARY KEY (id)
);

-- ----------------------------------------------------------------------------
-- 表 2/6：sys_role 角色表
--   存角色。role_name 给人看（页面上显示"编辑"），role_code 给程序看（代码里判断 "editor"）。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    role_name   VARCHAR(50)  NOT NULL,
    role_code   VARCHAR(50)  NOT NULL,
    status      TINYINT      DEFAULT 1,
    remark      VARCHAR(255) DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    deleted     TINYINT      DEFAULT 0,
    PRIMARY KEY (id)
);

-- ----------------------------------------------------------------------------
-- 表 3/6：sys_menu 菜单 / 权限点表
--   menu_type 三种取值：M 目录、C 菜单、F 按钮（按钮没有页面，只提供权限码）。
--   【为什么这张表没有 deleted 列】菜单是配置数据，删除就是真的删掉行（物理删除），
--   不需要像用户/角色那样保留"已删除"痕迹。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT      DEFAULT 0,
    menu_name   VARCHAR(50) NOT NULL,
    menu_type   CHAR(1)     NOT NULL,
    path        VARCHAR(100) DEFAULT NULL,
    icon        VARCHAR(50) DEFAULT NULL,
    perms       VARCHAR(100) DEFAULT NULL,
    sort        INT         DEFAULT 0,
    status      TINYINT     DEFAULT 1,
    create_time DATETIME    DEFAULT NULL,
    update_time DATETIME    DEFAULT NULL,
    PRIMARY KEY (id)
);

-- ----------------------------------------------------------------------------
-- 表 4/6：sys_user_role 用户-角色关联表
--   一行 = "某个用户拥有某个角色"。
--   【为什么没有 id、没有 deleted】关联表用"组合主键"(user_id, role_id)，
--   天然防止同一对关系被重复插入；关系数据没有保留价值，直接物理删除即可。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- ----------------------------------------------------------------------------
-- 表 5/6：sys_role_menu 角色-菜单关联表
--   一行 = "某个角色拥有某个菜单/权限点"。和上表一样用组合主键。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, menu_id)
);

-- ----------------------------------------------------------------------------
-- 表 6/6：biz_product 商品表（业务表模板）
--   这是"功能模板"示例表：将来你加自己的业务模块时，照着它建表即可。
--   【为什么价格用 DECIMAL(10,2) 而不是 DOUBLE】DOUBLE 是浮点数，
--   0.1 + 0.2 会算出 0.30000000000000004，做钱会有精度问题；
--   DECIMAL 是精确定点数，存 19.99 就是 19.99（Java 侧对应 BigDecimal）。
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS biz_product (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100)  NOT NULL,
    category    VARCHAR(50)   DEFAULT NULL,
    price       DECIMAL(10,2) DEFAULT 0,
    stock       INT           DEFAULT 0,
    status      TINYINT       DEFAULT 1,
    remark      VARCHAR(255)  DEFAULT NULL,
    create_time DATETIME      DEFAULT NULL,
    update_time DATETIME      DEFAULT NULL,
    deleted     TINYINT       DEFAULT 0,
    PRIMARY KEY (id)
);

-- ============================================================================
-- 索引（让查询变快的"目录"）
-- ----------------------------------------------------------------------------
-- 【什么是索引】没有索引时数据库要一行一行比对全表，加了索引就像书的目录，
--   能快速定位到数据。但索引会拖慢写入，所以只给真正会用来查询的列加。
-- 【为什么用 CREATE INDEX IF NOT EXISTS】和建表一样，保证脚本可以重复执行。
-- ============================================================================
CREATE INDEX IF NOT EXISTS idx_user_role_user ON sys_user_role(user_id);
CREATE INDEX IF NOT EXISTS idx_role_menu_role ON sys_role_menu(role_id);
CREATE INDEX IF NOT EXISTS idx_menu_parent ON sys_menu(parent_id);
CREATE INDEX IF NOT EXISTS idx_product_category ON biz_product(category);
