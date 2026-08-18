package com.hmdp.security;

import com.hmdp.dto.UserDTO;
import com.hmdp.exception.ForbiddenException;
import com.hmdp.exception.UnauthorizedException;
import com.hmdp.utils.UserHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoleAuthorizationAspectTest {

    private final RoleAuthorizationAspect aspect = new RoleAuthorizationAspect();

    @AfterEach
    void tearDown() {
        UserHolder.removeUser();
    }

    @Test
    void rejectsAnonymousUser() {
        RequireRole annotation = role(UserRole.ADMIN);
        assertThrows(UnauthorizedException.class, () -> aspect.authorize(annotation));
    }

    @Test
    void rejectsInsufficientRoleAndAllowsAdmin() {
        UserDTO user = new UserDTO();
        user.setId(1L);
        user.setRole("USER");
        UserHolder.saveUser(user);
        RequireRole annotation = role(UserRole.MERCHANT, UserRole.ADMIN);
        assertThrows(ForbiddenException.class, () -> aspect.authorize(annotation));

        user.setRole("ADMIN");
        assertDoesNotThrow(() -> aspect.authorize(annotation));
    }

    private RequireRole role(UserRole... roles) {
        RequireRole annotation = mock(RequireRole.class);
        when(annotation.value()).thenReturn(roles);
        return annotation;
    }
}
