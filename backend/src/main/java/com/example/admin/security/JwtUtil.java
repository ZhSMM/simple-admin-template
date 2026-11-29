package com.example.admin.security;

import com.example.admin.common.BusinessException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * 【文件职责】JWT 令牌的签发与解析
 * 【在架构中的位置】security 层，登录时签发令牌，之后每个请求由 AuthInterceptor 调用它解析
 * 【初学者先看这里】JWT 长得像这样，用三个点分成三段：
 *   头部.载荷.签名
 *   eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiIxIiwiaXNzIjoxMjM0NTY3ODkwIn0 . 4pcPyMD09olPSyXn...
 *
 * 【三个部分分别是什么】
 *   头部 Header：用什么算法签名（{"alg":"HS256"}）
 *   载荷 Payload：我们的数据（用户 id、用户名、过期时间）—— **注意它是 Base64 编码，不是加密！**
 *   签名 Signature：服务端用密钥对"头部+载荷"算出来的值
 *
 * 【安全底线】
 *   1. Payload 任何人都能解开看，所以**绝不能放密码、身份证号等敏感信息**
 *   2. 密钥（secret）一旦泄露，任何人都能伪造 Token —— 生产环境必须换成自己的并妥善保管
 *   3. 生产环境必须用 HTTPS，否则 Token 在传输途中会裸奔
 *
 * 【为什么用 JWT 而不是 Session】
 *   Session 要在服务器存"谁登录了"，多台服务器还得共享 Session（要引入 Redis）。
 *   JWT 把身份签进令牌里，服务器**什么都不用存**，天然适合水平扩展。
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    /** 签名密钥，来自 application.yml 的 simple-admin.jwt.secret */
    @Value("${simple-admin.jwt.secret}")
    private String secret;

    /** 令牌有效期（分钟），来自 application.yml */
    @Value("${simple-admin.jwt.expire-minutes:720}")
    private long expireMinutes;

    /**
     * 签发令牌
     *
     * 【为什么只放 userId 和 username】
     *   载荷里只放"标识身份"的信息，不放"权限信息"。
     *   因为权限会变：用户改了角色，旧令牌里的权限就过期了。
     *   权限每次请求都去数据库查（见 AuthInterceptor），数据永远是最新的。
     *   代价是每次请求多两次数据库查询 —— 这是"数据正确性"和"性能"的取舍。
     *
     * @param userId   用户 id，写进 subject
     * @param username 用户名，写进自定义 claim
     * @return 形如 xxx.yyy.zzz 的令牌字符串
     */
    public String generateToken(Long userId, String username) {
        Date now = new Date();
        Date expireAt = new Date(now.getTime() + expireMinutes * 60 * 1000);

        return Jwts.builder()
                .subject(String.valueOf(userId))   // subject 是 JWT 的标准字段，放用户 id 最合适
                .claim("username", username)        // 自定义字段放用户名
                .issuedAt(now)                      // 签发时间
                .expiration(expireAt)               // 过期时间
                .signWith(getSignKey())             // 用密钥签名
                .compact();                         // 拼成字符串
    }

    /**
     * 解析令牌，取出用户 id
     *
     * 【为什么失败时抛 401 而不是返回 null】
     *   令牌无效只有两种可能：过期了，或者被人篡改了。
     *   两种情况对用户来说都是一样的："你的登录状态没了，请重新登录"。
     *   抛 BusinessException(401, ...) 让 AuthInterceptor 统一转成 401 响应。
     *
     * @param token 令牌字符串
     * @return 令牌里的用户 id
     */
    public Long parseUserId(String token) {
        try {
            Claims claims = Jwts.parser()
                    // JJWT 0.12.x 的写法：先给密钥，再解析
                    .verifyWith(getSignKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (Exception e) {
            // 令牌过期、签名不匹配、格式非法……全都归为"登录失效"
            log.debug("JWT 解析失败: {}", e.getMessage());
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
    }

    /**
     * 把配置里的字符串密钥变成 JJWT 能用的 SecretKey
     *
     * 【为什么密钥至少要 32 字节】
     *   HS256 算法要求密钥长度 ≥ 256 位（32 字节），
     *   否则 JJWT 会直接抛异常。配置里的 secret 必须够长。
     */
    private SecretKey getSignKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
