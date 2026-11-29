package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 【文件职责】角色表 sys_role 的实体类：数据库里的一行角色记录，对应这里的一个 SysRole 对象
 * 【在架构中的位置】entity 层（数据层的最底下一层）。
 *               上一层是 service 层（写业务规则，比如"admin 角色不允许删除"），
 *               下一层是数据库（由 mapper 层负责访问）。
 * 【初学者先看这里】角色是 RBAC 权限模型的核心：
 *               用户 →（sys_user_role）→ 角色 →（sys_role_menu）→ 菜单/权限点。
 *               两张关联表把这个"用户 → 角色 → 权限"的两跳查询串了起来。
 */
@TableName("sys_role")
public class SysRole {

    /**
     * 主键 id，由数据库自增生成。
     * 【IdType.AUTO】主键交给数据库生成，插入后 MyBatis-Plus 会自动把 id 回填到本对象。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色名称，给人看，例如"编辑""访客"。
     * 【为什么要和 roleCode 分开】名字经常被管理员改（"编辑"改成"内容编辑员"），
     * 如果程序直接判断名字，改一次名字程序逻辑就全错了。
     */
    private String roleName;

    /**
     * 角色编码，给程序看，例如 admin、editor、guest。
     * 【关键】后端判断权限时用的是这个字段（role_code = 'admin' 就是超级管理员），
     * 改名不影响程序逻辑。命名习惯：全小写单词。
     */
    private String roleCode;

    /**
     * 状态：1 = 正常，0 = 停用（停用后该角色的权限不再生效）。
     */
    private Integer status;

    /** 备注，管理员随手写点什么 */
    private String remark;

    /** 创建时间，对应数据库的 DATETIME 列 */
    private LocalDateTime createTime;

    /** 更新时间，每次修改记录时由 Service 层刷新 */
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0 = 没删除，1 = 已删除。
     * 【@TableLogic 的作用】查询自动带 deleted = 0；deleteById 时改成 UPDATE 标记删除。
     */
    @TableLogic
    private Integer deleted;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok】见 SysUser 类里的说明：本项目刻意让 getter/setter 手写可见。

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
