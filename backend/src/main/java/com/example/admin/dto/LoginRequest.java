package com.example.admin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 【文件职责】登录请求参数：接收前端传来的"账号 + 密码"
 * 【在架构中的位置】dto 层（数据传送对象）。它的上一层是 controller 层（接收 HTTP 请求），
 *               下一层是 service 层（校验 + 查数据库 + 生成 Token）。
 * 【初学者先看这里】dto = Data Transfer Object（数据传输对象），
 *               它的职责只有一个：「把前端传来的数据接住，并声明校验规则」。
 *               @NotBlank 这类注解就是校验规则，controller 方法参数上加一个 @Valid，
 *               Spring 就会在进入方法体之前自动检查，不合格直接返回 400，
 *               方法体里就不用自己写 if 判断了。
 */
public class LoginRequest {

    /**
     * 用户名，不能为空。
     * 【@NotBlank 比 @NotNull 严格在哪】@NotNull 只管"不能是 null"，
     * 而 @NotBlank 连空字符串（""）和全是空格的字符串（"   "）都不放过，
     * 对"用户填了框但没打字"这种场景更合适。
     */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /**
     * 密码，不能为空。
     * 【注意】这里不写长度下限的注解，因为"密码至少 6 位"是注册/改密码的规则，
     * 而登录时只需要判断填了没有——密码长度不对会自然地"校验不通过"，
     * 提示"密码错误"比提示"密码太短"更安全（不泄露账号规则）。
     */
    @NotBlank(message = "密码不能为空")
    private String password;

    // ==================== 下面手写 getter / setter ====================
    // 【为什么不用 Lombok】见 entity/SysUser.java 里的说明：本项目刻意让 getter/setter 手写可见。
    // 另外 DTO 用 setter 很重要：JSON 反序列化时，Spring 会调用 setter 把前端传来的值塞进对象。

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
}
