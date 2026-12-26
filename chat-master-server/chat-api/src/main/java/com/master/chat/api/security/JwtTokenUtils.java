package com.master.chat.api.security;

import com.master.chat.common.constant.AuthConstant;
import com.master.chat.common.constant.RedisConstants;
import com.master.chat.common.constant.StringPoolConstant;
import com.master.chat.common.exception.ValidateException;
import com.master.chat.framework.util.ApplicationContextUtil;
import com.master.chat.framework.validator.ValidatorUtil;
import com.master.chat.sys.service.impl.ResourceServiceImpl;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/**
 * JWT工具类
 *
 * @author: Yang
 * @date: 2023/01/31
 * @version: 1.0.0
 * https://chatmaster.top
 * Copyright Ⓒ 2023 熊扬软件开发工作室 Limited All rights reserved.
 */
public class JwtTokenUtils {

    /**
     * 密钥
     */
    private static final String SECRET = "chatmaster888";

    /**
     * 签名密钥：jjwt 0.12 要求 HS512 密钥不少于 64 字节，这里由 SECRET 经 SHA-512 派生为 512 位密钥
     */
    private static final SecretKey SIGNING_KEY = createSigningKey();

    private static SecretKey createSigningKey() {
        try {
            byte[] keyBytes = MessageDigest.getInstance("SHA-512").digest(SECRET.getBytes(StandardCharsets.UTF_8));
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("初始化JWT签名密钥失败", e);
        }
    }

    /**
     * 获取登录用户信息
     *
     * @return
     */
    public static UserDetail getLoginUser() {
        return getUserDetail(getAuthentication());
    }

    /**
     * 生成令牌
     *
     * @param userDetails 用户
     * @return 令牌
     */
    public static String generateToken(Authentication authentication) {
        UserDetail userDetail = getUserDetail(authentication);
        Map<String, Object> claims = new HashMap<>(16);
        claims.put("id", userDetail.getId());
        claims.put("uid", userDetail.getUid());
        claims.put("sessionId", userDetail.getSessionId());
        claims.put("username", userDetail.getUsername());
        claims.put("admind", userDetail.getAdmind());
        claims.put("role", userDetail.getRole());
        return Jwts.builder()
                .claims(claims)
                // 用户名写入标题
                .subject(userDetail.getUsername())
                .expiration(new Date(System.currentTimeMillis() + RedisConstants.EXPIRE_TIME))
                .signWith(SIGNING_KEY, Jwts.SIG.HS512)
                .compact();
    }

    /**
     * 根据请求令牌获取登录认证信息
     *
     * @param request
     * @return
     */
    public static Authentication getAuthenticationeFromToken(String token) {
        if (ValidatorUtil.isNull(token)) {
            throw new ValidateException("token不能为空");
        }
        Authentication authentication = getAuthentication();
        if (ValidatorUtil.isNotNull(authentication)) {
            return authentication;
        }
        //解析 Token
        UserDetail userDetail = getUserDetailFromToken(token);
        // 得到 权限（角色）
        //Set<String> permissions = JSON.parseObject(JSON.toJSONString(claims.get("authorities")), Set.class);
        Collection<SimpleGrantedAuthority> authorities = new ArrayList<>();
        if (1 == userDetail.getRole()) {
            Set<String> permissions = ApplicationContextUtil.getBean(ResourceServiceImpl.class).listButtonResourceBySysUser(userDetail.getId(), userDetail.getUsername()).getData();
            Optional.ofNullable(permissions).ifPresent(v -> v.stream().forEach(d -> authorities.add(new SimpleGrantedAuthority(d))));
        }
        // 返回验证令牌
        return new UsernamePasswordAuthenticationToken(userDetail, null, authorities);
    }

    /**
     * 从令牌中获取用户信息
     *
     * @param token 令牌
     * @return 数据声明
     */
    public static UserDetail getUserDetailFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        Long id = Long.valueOf(claims.get("id").toString());
        String sessionId = Optional.ofNullable(claims.get("sessionId")).map(v -> v.toString()).orElse(StringPoolConstant.EMPTY);
        String username = Optional.ofNullable(claims.get("username")).map(v -> v.toString()).orElse(StringPoolConstant.EMPTY);
        String uid = Optional.ofNullable(claims.get("uid")).map(v -> v.toString()).orElse(StringPoolConstant.EMPTY);
        Boolean admind = Optional.ofNullable(claims.get("admind")).map(v -> Boolean.valueOf(v.toString())).orElse(false);
        Integer role = Optional.ofNullable(claims.get("role")).map(v -> Integer.valueOf(v.toString())).orElse(0);
        return new UserDetail(id, uid, sessionId, username, admind, role);
    }


    /**
     * 从令牌中获取数据声明
     *
     * @param token 令牌
     * @return 数据声明
     */
    private static Claims getClaimsFromToken(String token) {
        // 解析 Token
        Claims claims = Jwts.parser()
                // 验签
                .verifyWith(SIGNING_KEY)
                .build()
                // 去掉 Bearer
                .parseSignedClaims(token.replace(AuthConstant.JWT_TOKEN_PREFIX, StringPoolConstant.EMPTY))
                .getPayload();
        return claims;
    }

    /**
     * 获取 Authentication
     *
     * @return
     */
    private static Authentication getAuthentication() {
        if (SecurityContextHolder.getContext() == null) {
            return null;
        }
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 获取登录用户信息
     *
     * @param authentication 认证信息
     * @return
     */
    public static UserDetail getUserDetail(Authentication authentication) {
        if (ValidatorUtil.isNull(authentication)) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (ValidatorUtil.isNotNull(principal) && principal instanceof UserDetail) {
            return ((UserDetail) principal);
        }
        return null;
    }

}