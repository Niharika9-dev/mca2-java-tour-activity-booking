package com.hcl.j11.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** {@code app.jwt.*} — the HS256 secret must be at least 32 bytes; startup fails otherwise. */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "app.jwt.secret (JWT_SECRET) must be at least 32 characters") String secret,
        @Min(60) long expirationSeconds,
        @NotBlank String issuer) {
}
