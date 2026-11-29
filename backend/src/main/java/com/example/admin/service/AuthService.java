package com.example.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.admin.common.BusinessException;
import com.example.admin.dto.LoginRequest;
import com.example.admin.dto.LoginResponse;
import com.example.admin.entity.SysUser;
import com.example.admin.mapper.SysUserMapper;
import com.example.admin.security.JwtUtil;
import com.example.admin.security.LoginUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 【文件职责】
 * 负责"登录"这一件事：校验账号密码 → 生成 Token → 汇总这个用户的角色和权限 → 返回登录结果。
 *
 * 【在架构中的位置】
 * 它属于 service 层，上游是 Controller（POST /api/auth/login），下游是 Mapper（SysUserMapper）
 * 以及 SysUserService（复用"查用户 + 角色 + 权限"的逻辑）。
 *
 * 【初学者先看这里】
 * 1. 登录接口是**唯一不需要 Token 的接口**，所以它不依赖拦截器放行逻辑。
 * 2. 密码在数据库里存的是 BCrypt 哈希，**不是明文**。
 *    校验密码只能用 passwordEncoder.matches(用户输入的明文, 数据库里的哈希)，
 *    它内部会做一次哈希比对，返回 true / false。
 * 3. 为什么"用户不存在"和"密码错误"要报同一句话？
 *    因为如果分开报错，攻击者可以用"用户名不存在"来枚举出系统里有哪些账号，
 *    这叫"用户名枚举漏洞"。统一报"用户名或密码错误"最安全。
 * 4. JWT 是无状态的：服务端不存登录状态，所有信息都签在 Token 里。
 */
@Service
public class AuthService {

    /** 用户表 Mapper：查用户 */
    private final SysUserMapper sysUserMapper;
    /** 用户服务：复用它来查"这个用户有哪些角色和权限"，避免逻辑写两遍 */
    private final SysUserService sysUserService;
    /** JWT 工具：生成 Token */
    private final JwtUtil jwtUtil;
    /** 密码编码器：校验密码用（BCryptPasswordEncoder 这个 bean 由配置类提供） */
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 【构造器注入】
     * 把需要的依赖从"外面"传进来。Spring 启动时会自动找到对应的 bean 塞进来。
     * 为什么用构造器注入而不是 @Autowired 标字段？
     * 因为字段注入会让对象"先被 new 出来、再被偷偷塞依赖"，字段可能是 null；
     * 构造器注入能在 new 的那一刻就保证依赖齐全，而且字段可以声明成 final（不可篡改）。
     *
     * @param sysUserMapper   用户表 Mapper
     * @param sysUserService  用户服务
     * @param jwtUtil         JWT 工具
     * @param passwordEncoder 密码编码器
     */
    @Autowired
    public AuthService(SysUserMapper sysUserMapper,
                       SysUserService sysUserService,
                       JwtUtil jwtUtil,
                       BCryptPasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserService = sysUserService;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 【登录】
     * 做什么：校验用户名密码 → 检查账号是否被停用 → 生成 Token → 带上角色和权限返回。
     *
     * 为什么这么做设计？
     * 1. 用 LambdaQueryWrapper 按用户名精确查询，因为用户名是登录账号，必须唯一。
     * 2. 密码校验和"用户不存在"要写在**同一个 if** 里，用 `||` 短路：
     *    `user == null || !passwordEncoder.matches(...)`。
     *    为什么强调短路？因为 Java 的 || 从左到右求值：
     *    如果 user 为 null，第二个条件根本不会被计算，
     *    所以不会出现"拿 null 去调 getPassword() 导致空指针异常"的情况。
     *    如果写成 `!matches(...) || user == null`，就会先对 null 调 getPassword() 而崩溃。
     * 3. 停用的账号要单独报 403（无权限），而不是 400（参数错误），
     *    这样前端能区分"密码打错了"和"账号被管理员关了"。
     *
     * @param request 前端传来的 { username, password }
     * @return 登录结果：token + 用户信息 + 角色编码 + 权限码
     */
    public LoginResponse login(LoginRequest request) {
        // 第 1 步：按用户名查用户
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.getUsername()));

        // 第 2 步：校验用户存在 + 密码正确（注意 || 的短路顺序！）
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(400, "用户名或密码错误");
        }

        // 第 3 步：账号被停用（status = 0）就不给登录
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被停用，请联系管理员");
        }

        // 第 4 步：生成 Token（Token 里签了 userId 和 username）
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());

        // 第 5 步：查出这个用户的角色和权限（两跳：用户 → 角色 → 菜单权限）
        LoginUser loginUser = sysUserService.loadLoginUser(user.getId());

        // 第 6 步：组装返回值
        LoginResponse response = new LoginResponse();
        response.setToken(token);
        // 用户信息用 getById 转成 UserVO（里面带角色 id、角色名）
        response.setUserInfo(sysUserService.getById(user.getId()));
        response.setRoles(loginUser.getRoles());
        response.setPermissions(loginUser.getPermissions());
        return response;
    }
}
