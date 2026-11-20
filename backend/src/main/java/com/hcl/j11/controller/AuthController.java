package com.hcl.j11.controller;

import com.hcl.j11.dto.auth.AuthResponse;
import com.hcl.j11.dto.auth.LoginRequest;
import com.hcl.j11.dto.auth.RegisterRequest;
import com.hcl.j11.dto.auth.UserResponse;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Auth endpoints consumed by the Angular AuthService:
 * <ul>
 *   <li>POST /api/v1/auth/register  -> 201 AuthResponse</li>
 *   <li>POST /api/v1/auth/login     -> 200 AuthResponse</li>
 *   <li>GET  /api/v1/auth/me        -> 200 User (requires Bearer token)</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ResponseEntity.ok(authService.currentUser(principal.getUserId()));
    }
}
