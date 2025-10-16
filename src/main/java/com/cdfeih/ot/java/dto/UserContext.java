package com.cdfeih.ot.java.dto;

import com.alibaba.ttl.TransmittableThreadLocal;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

/**
 * @author hanfei@shareetech.com
 * @since 2025/4/27 10:05
 */
@Slf4j
@Data
public class UserContext {

    private static final TransmittableThreadLocal<SecurityUser> USER_HOLDER = new TransmittableThreadLocal<>();

    /**
     * 设置上下文用户信息
     *
     * @param user 用户信息
     */
    public static void setUserContext(SecurityUser user) {
        USER_HOLDER.set(user);
    }

    /**
     * 获取上下文用户信息
     *
     * @return 用户信息
     */
    public static SecurityUser getUserContext() {
        return USER_HOLDER.get();
    }

    /**
     * 清除上下文用户信息
     */
    public static void remove() {
        USER_HOLDER.remove();
    }

    /**
     * 从认证中获取用户信息并设置到上下文中
     */
    public static void setUserContextByAuthentication() {
        // todo 从认证中获取用户信息
        setUserContext(new SecurityUser());
    }
}
