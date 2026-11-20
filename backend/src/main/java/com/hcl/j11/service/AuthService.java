package com.hcl.j11.service;

import com.hcl.j11.dto.auth.AuthResponse;
import com.hcl.j11.dto.auth.LoginRequest;
import com.hcl.j11.dto.auth.RegisterRequest;
import com.hcl.j11.dto.auth.UserResponse;
import com.hcl.j11.entity.Operator;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.UserRole;
import com.hcl.j11.exception.ConflictException;
import com.hcl.j11.exception.ResourceNotFoundException;
import com.hcl.j11.repository.OperatorRepository;
import com.hcl.j11.repository.UserRepository;
import com.hcl.j11.security.AppUserPrincipal;
import com.hcl.j11.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OperatorRepository operatorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, OperatorRepository operatorRepository,
                       PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.operatorRepository = operatorRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalizeEmail(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = userRepository.save(new User(
                req.fullName().trim(),
                email,
                normalizePhone(req.phone()),
                passwordEncoder.encode(req.password()),
                req.role()));

        if (user.getRole() == UserRole.OPERATOR) {
            // Business profile starts with the owner's name; editable later from the operator dashboard.
            operatorRepository.save(new Operator(user, user.getFullName()));
        }

        return issueToken(new AppUserPrincipal(user), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        // Throws BadCredentialsException / DisabledException -> 401 / 403 via GlobalExceptionHandler.
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizeEmail(req.email()), req.password()));
        AppUserPrincipal principal = (AppUserPrincipal) auth.getPrincipal();
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return issueToken(principal, UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(Long userId) {
        return userRepository.findById(userId)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private AuthResponse issueToken(AppUserPrincipal principal, UserResponse user) {
        return AuthResponse.bearer(jwtService.generateToken(principal), jwtService.getExpirationSeconds(), user);
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** "+919876543210" / "+91 98765 43210" -> "+91 98765 43210" (matches DB check constraint). */
    static String normalizePhone(String phone) {
        String digits = phone.replaceAll("\\D", "");
        String local = digits.substring(digits.length() - 10);
        return "+91 " + local.substring(0, 5) + " " + local.substring(5);
    }
}
