package com.example.admin.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 【文件职责】全局异常处理器：把后端抛出的各种异常，统一翻译成 { code, msg, data } 响应
 * 【在架构中的位置】common 层，是所有 Controller 的"最后一道兜底"
 * 【初学者先看这里】@RestControllerAdvice 这个注解的意思是：
 *   "我是一个能处理全局异常的 Controller 增强器"。
 *   有了它，你在 Service 里直接 throw new BusinessException("用户名已存在")，
 *   前端就能收到 {"code":400,"msg":"用户名已存在"}，
 *   而不需要在每个 Controller 方法里写 try-catch。
 *
 * 【为什么要分这么多个处理分支】
 *   不同异常要给用户不同的反馈：
 *   - 业务异常    → 原样把中文提示告诉用户
 *   - 参数校验错  → 告诉用户"哪个字段填错了"
 *   - 未知异常    → 只告诉用户"系统繁忙"，**真实堆栈只记在服务器日志里**
 *                  （把堆栈暴露给前端等于泄露系统信息，是安全大忌）
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理业务异常（Service 层主动抛出的）
     *
     * 【为什么这类错误不记 error 日志】
     *   "用户名已存在"是用户的正常操作反馈，不是系统故障。
     *   记成 error 会让真正的故障淹没在噪声里。
     */
    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusinessException(BusinessException e) {
        return R.fail(e.getCode(), e.getMessage());
    }

    /**
     * 处理 @RequestBody + @Valid 的参数校验失败
     *
     * 【什么时候会走到这里】
     *   Controller 方法上写了 @Valid，而请求体里的字段违反了 DTO 上的注解
     *   （比如用户名是空的、密码少于 6 位），Spring 会抛出这个异常。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        // getFieldError() 拿到的是第一个出错的字段，只提示第一个就够了，
        // 太多提示反而让用户不知道该先改哪个
        FieldError fieldError = e.getBindingResult().getFieldError();
        String message = fieldError != null ? fieldError.getDefaultMessage() : "参数校验失败";
        return R.fail(400, message);
    }

    /**
     * 处理表单/查询参数绑定失败（@RequestParam 上的 @Min、@NotBlank 等）
     *
     * 【为什么和上面分开写】
     *   方法一体的参数和 URL 上带的参数，Spring 校验后抛的异常类型不同，
     *   但对用户来说都是"你填的参数不对"，所以给一样的提示。
     */
    @ExceptionHandler({BindException.class, ConstraintViolationException.class})
    public R<Void> handleBindException(Exception e) {
        String message = "参数校验失败";
        if (e instanceof BindException bindException) {
            FieldError fieldError = bindException.getFieldError();
            if (fieldError != null) {
                message = fieldError.getDefaultMessage();
            }
        } else if (e instanceof ConstraintViolationException violationException) {
            message = violationException.getConstraintViolations().stream()
                    .map(v -> v.getMessage())
                    .findFirst()
                    .orElse("参数校验失败");
        }
        return R.fail(400, message);
    }

    /**
     * 兜底处理：所有没被上面接住的异常都会走到这里
     *
     * 【为什么要写这一段】
     *   没有兜底时，Spring 会返回它自己的默认错误页（一个 JSON 堆栈），
     *   前端拿到的结构不是 { code, msg, data }，前端拦截器会解析失败。
     *
     * 【为什么要 log.error 而不是把消息返回给前端】
     *   异常消息里可能包含表名、SQL、文件路径等内部信息。
     *   用户只需要知道"出错了，请稍后再试"，细节留给日志排查。
     */
    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception e) {
        log.error("系统异常，请检查后端日志", e);
        return R.fail(500, "系统繁忙，请稍后再试");
    }
}
