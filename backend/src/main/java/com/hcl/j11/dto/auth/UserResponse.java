package com.hcl.j11.dto.auth;

import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.UserRole;

/** Angular `User`: { userId, fullName, email, phone?, role }. */
public record UserResponse(Long userId, String fullName, String email, String phone, UserRole role) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getUserId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getRole());
    }
}
