package com.example.admin.common;

/**
 * 【文件职责】业务异常：表示"用户操作不合法"这类预期内的错误
 * 【在架构中的位置】common 层，由 Service 层抛出，由 GlobalExceptionHandler 统一翻译成响应
 * 【初学者先看这里】为什么不用 new RuntimeException("用户名已存在")？
 *   因为那样的话全局异常处理器无法区分"预期内的业务错误"和"意料之外的程序 bug"：
 *   前者应该把中文提示原样返回给用户，后者应该记日志并返回"系统繁忙"。
 *   BusinessException 携带一个明确的 code，让处理器能分清两者。
 *
 * 【什么时候抛这个异常】
 *   - 用户名已存在
 *   - 密码太短
 *   - 角色下还有用户，不能删
 *   - 没有权限（非管理员越权操作）
 *   - 资源不存在
 *
 * 【什么时候不该抛】
 *   空指针、数组越界这类"代码写错了"的异常，**不要**用 BusinessException 包装，
 *   应该让它自然抛出去，由 GlobalExceptionHandler 的兜底分支记日志。
 */
public class BusinessException extends RuntimeException {

    /** 业务状态码，会原样放进响应体的 code 字段 */
    private final Integer code;

    /**
     * 默认 400（参数/业务错误）
     *
     * @param message 给用户看的中文提示
     */
    public BusinessException(String message) {
        this(400, message);
    }

    /**
     * 指定错误码
     *
     * @param code    400 参数错 / 401 未登录 / 403 无权限 / 404 不存在
     * @param message 给用户看的中文提示
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    public Integer getCode() {
        return code;
    }
}
