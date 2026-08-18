package com.hmdp.security;

import com.hmdp.dto.UserDTO;
import com.hmdp.exception.ForbiddenException;
import com.hmdp.exception.UnauthorizedException;
import com.hmdp.utils.UserHolder;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Aspect
@Component
public class RoleAuthorizationAspect {

    @Before("@annotation(requireRole)")
    public void authorize(RequireRole requireRole) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            throw new UnauthorizedException("请先登录");
        }
        boolean allowed = Arrays.stream(requireRole.value())
                .anyMatch(role -> role.name().equalsIgnoreCase(user.getRole()));
        if (!allowed) {
            throw new ForbiddenException("当前角色无权执行此操作");
        }
    }
}

