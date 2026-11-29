package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 【文件职责】用户-角色关联表 sys_user_role 的实体类：一行代表"某个用户拥有某个角色"
 * 【在架构中的位置】entity 层（数据层的最底下一层），由 mapper 层负责读写数据库。
 * 【初学者先看这里】这是一张"桥表"。RBAC 权限模型里用户和角色是多对多关系
 *               （一个用户有多个角色，一个角色也能给多个用户），
 *               关系型数据库没法直接存"多对多"，所以要用这样一张中间表来搭桥。
 *
 * 【⚠️ 给 Service 层同学的重要提醒】
 *   这个类**没有 @TableId**，因为它用"组合主键"(user_id, role_id)。
 *   MyBatis-Plus 的 selectById / updateById / deleteById 都要求实体有单个主键，
 *   在这个类上调用它们会在运行时抛异常。
 *   正确用法示例：
 *     删除某个用户的全部角色：
 *       mapper.delete(Wrappers.lambdaQuery().eq(SysUserRole::getUserId, userId));
 *     查询某个用户的全部角色：
 *       mapper.selectList(Wrappers.lambdaQuery().eq(SysUserRole::getUserId, userId));
 */
@TableName("sys_user_role")
public class SysUserRole {

    /**
     * 用户 id，对应 sys_user.id。
     */
    private Long userId;

    /**
     * 角色 id，对应 sys_role.id。
     */
    private Long roleId;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok】见 SysUser 类里的说明：本项目刻意让 getter/setter 手写可见。

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }
}
