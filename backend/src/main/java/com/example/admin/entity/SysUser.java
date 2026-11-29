package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 【文件职责】用户表 sys_user 的实体类：数据库里的一行用户记录，对应这里的一个 SysUser 对象
 * 【在架构中的位置】entity 层（数据层的最底下一层）。
 *               上一层是 service 层（写业务规则，比如"密码必须加密""不能停用自己"），
 *               下一层是数据库（由 mapper 层负责访问，实体类自己不会碰数据库）。
 * 【初学者先看这里】类上面三个注解是 MyBatis-Plus 的"约定"，读懂它们就知道
 *               这个类跟哪张表、哪个主键、哪个删除标记是对应的：
 *                 @TableName("sys_user") —— 我对应哪张表
 *                 @TableId             —— 我哪个字段是主键，主键从哪来
 *                 @TableLogic          —— 我哪个字段是"逻辑删除标记"
 */
@TableName("sys_user")
public class SysUser {

    /**
     * 主键 id，由数据库自增生成。
     * 【为什么用 Long 而不是 Integer】自增 id 理论上可以很大，
     * Long 占 8 字节能表示约 9.2×10^18，Integer 只有约 2.1×10^9，迟早会溢出。
     * 【IdType.AUTO 是什么意思】把主键交给数据库生成（表里的 AUTO_INCREMENT），
     * 插入成功后 MyBatis-Plus 会把数据库生成的 id 自动回填到当前这个对象上，
     * 所以 service 层 insert 之后不用再自己去查一次 id。
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 登录账号，例如 admin。
     * 【为什么数据库上没有唯一索引】因为本项目用"逻辑删除"：
     * 删掉一个 tom 之后还想再建一个 tom，数据库唯一索引会直接报错拒绝。
     * 所以唯一性交给 Service 层用代码检查，更灵活。
     */
    private String username;

    /**
     * 登录密码。
     * 【重要】这里存的是 BCrypt 哈希值，绝不是明文。
     * 哈希不可逆，数据库泄露了也还原不出密码；BCrypt 还自带"加盐"，
     * 相同的密码每次加密结果都不一样，暴力破解难度大幅提高。
     */
    private String password;

    /** 昵称，页面上显示给人看的名字，例如"超级管理员" */
    private String nickname;

    /** 邮箱，可用于发通知、找回密码 */
    private String email;

    /**
     * 状态：1 = 正常（允许登录），0 = 停用（禁止登录）。
     * 【为什么不用 Boolean 而是 Integer】0/1 的整数更贴合"以后可能有第 3 种状态"的扩展需求，
     * 而且数据库的 TINYINT 和 Java 的 Integer 对接最省事。
     */
    private Integer status;

    /** 备注，管理员随手写点什么，不参与任何业务判断 */
    private String remark;

    /**
     * 创建时间，对应数据库的 DATETIME 列。
     * 【为什么用 LocalDateTime 而不是旧的 Date】LocalDateTime 是"不带时区"的时间类型，
     * 存进去是什么时间、取出来就是什么时间，不会像旧版 Date 那样受机器默认时区影响。
     */
    private LocalDateTime createTime;

    /** 更新时间，每次修改记录时由 Service 层刷新 */
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0 = 没删除，1 = 已删除。
     * 【什么是逻辑删除】不真的把这行数据从表里删掉，而是打个"已删除"的标记，
     * 这样数据还能追溯（谁在什么时候删的），想恢复只要把标记改回 0 即可。
     * 【@TableLogic 的作用】MyBatis-Plus 看到它就会自动做两件事：
     *   1. 查询时自动加上 deleted = 0 条件（查不到"已删除"的数据）；
     *   2. 调用 deleteById 时执行 UPDATE 把 deleted 改成 1，而不是真的 DELETE。
     */
    @TableLogic
    private Integer deleted;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok 的 @Data】本项目刻意不引入 Lombok，
    // 目的就是让你看清楚"字段 ↔ getter/setter"的对应关系，
    // 以及 JavaBean 规范（Spring / Jackson 靠这套规范自动读写属性）到底是什么。

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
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
