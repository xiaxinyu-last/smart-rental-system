package com.cie.rental.security;

import com.cie.rental.common.BizException;
import com.cie.rental.entity.SysUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 获取当前登录用户工具。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static SysUser currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser lu) {
            return lu.getUser();
        }
        throw new BizException(401, "未登录");
    }

    public static Long currentUserId() {
        return currentUser().getId();
    }

    public static String currentRole() {
        return currentUser().getRole();
    }
}
