package com.hcl.j11.security;

import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ApiException;
import org.springframework.http.HttpStatus;

/** Small helpers around the authenticated principal. */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AppUserPrincipal require(AppUserPrincipal principal) {
        if (principal == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required. Please sign in.");
        }
        return principal;
    }

    public static boolean is(AppUserPrincipal principal, UserRole role) {
        return principal != null && principal.getRole() == role;
    }

    public static boolean isAdmin(AppUserPrincipal principal) {
        return is(principal, UserRole.ADMIN);
    }
}
