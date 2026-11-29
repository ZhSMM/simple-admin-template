package com.example.admin.common;

/**
 * 【文件职责】后端所有接口的统一响应格式
 * 【在架构中的位置】common 层，被 Controller 和全局异常处理器共同使用
 * 【初学者先看这里】这个类只有三个字段，但它是前后端约定的"合同"：
 *   前端永远只会收到 { code, msg, data } 这种结构，不用为每种接口写不同的解析逻辑
 *
 * 【为什么要有统一响应体】
 *   假设不加统一格式，登录接口返回的是 {"token": "..."}，
 *   删除接口返回的是 {"success": true}，出错时返回的是 {"error": "..."}……
 *   前端就得为每个接口写不同的判断，写到最后没人愿意维护。
 *   统一之后前端只写一行：if (res.code === 200) { ... }
 *
 * 【code 的取值约定】（前端据此决定"跳登录页"还是"弹错误提示"）
 *   200 成功 / 400 参数或业务错误 / 401 未登录或令牌失效 / 403 无权限 / 404 资源不存在 / 500 服务器异常
 */
public class R<T> {

    /** 业务状态码，见类注释里的约定 */
    private Integer code;

    /** 提示文案。成功时是 "success"，失败时是给人看的中文说明（前端直接弹出来） */
    private String msg;

    /** 业务数据。失败时为 null */
    private T data;

    public R() {
    }

    public R(Integer code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    /**
     * 成功，且带业务数据
     *
     * 【为什么写两个 ok 方法】
     *   有的接口要返回数据（查询列表），有的只是"做完了"（新增成功）。
     *   分成两个方法后，调用处一眼能看出这个接口到底返不返回数据。
     */
    public static <T> R<T> ok(T data) {
        return new R<>(200, "success", data);
    }

    /** 成功，但没有业务数据 */
    public static <T> R<T> ok() {
        return new R<>(200, "success", null);
    }

    /**
     * 失败
     *
     * 【为什么不把 code 固定在 400】
     *   因为有些错误不是 400：无权限是 403、没登录是 401。
     *   把 code 作为参数传进来，调用处才能表达准确的错误类型。
     */
    public static <T> R<T> fail(Integer code, String msg) {
        return new R<>(code, msg, null);
    }

    public Integer getCode() {
        return code;
    }

    public void setCode(Integer code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
