package com.hcl.j11.dto.auth;

/**
 * Angular `AuthResponse`:
 * <pre>{ "jwtToken": "...", "tokenType": "Bearer", "expiresIn": 28800, "user": { ... } }</pre>
 */
public record AuthResponse(String jwtToken, String tokenType, long expiresIn, UserResponse user) {

    public static AuthResponse bearer(String jwtToken, long expiresIn, UserResponse user) {
        return new AuthResponse(jwtToken, "Bearer", expiresIn, user);
    }
}
