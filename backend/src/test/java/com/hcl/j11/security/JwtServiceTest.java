package com.hcl.j11.security;

import com.hcl.j11.config.JwtProperties;
import com.hcl.j11.entity.User;
import com.hcl.j11.entity.enums.UserRole;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure unit tests — no Spring context or Oracle connection required. */
class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes-long";
    /** Same hash as database/seed_data.sql. */
    private static final String SEED_HASH = "$2a$10$Gg1cPJ4cVob.hcPXmch5E.riqrCc9aEmvjJ48JD1.Ml6KTWlXLHmK";

    private final JwtService jwtService = new JwtService(new JwtProperties(SECRET, 3600, "j11-tour-booking"));

    private AppUserPrincipal principal() {
        User user = new User("Aarav Sharma", "traveler@j11.in", "+91 98765 43210", SEED_HASH, UserRole.TRAVELER);
        ReflectionTestUtils.setField(user, "userId", 101L);
        return new AppUserPrincipal(user);
    }

    @Test
    void generatedTokenRoundTripsClaimsExpectedByAngular() {
        String token = jwtService.generateToken(principal());

        Optional<Claims> claims = jwtService.parse(token);

        assertThat(token.split("\\.")).hasSize(3);
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("traveler@j11.in");
        assertThat(claims.get().get(JwtService.CLAIM_USER_ID, Long.class)).isEqualTo(101L);
        assertThat(claims.get().get(JwtService.CLAIM_ROLE, String.class)).isEqualTo("TRAVELER");
        assertThat(claims.get().getExpiration()).isAfter(claims.get().getIssuedAt());
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateToken(principal());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        assertThat(jwtService.parse(tampered)).isEmpty();
        assertThat(jwtService.parse("not-a-jwt")).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = new JwtService(new JwtProperties("another-secret-that-is-also-32-bytes-long!!", 3600, "j11-tour-booking"));
        assertThat(jwtService.parse(other.generateToken(principal()))).isEmpty();
    }

    @Test
    void seedPasswordHashMatchesPassword123() {
        assertThat(new BCryptPasswordEncoder(10).matches("password123", SEED_HASH)).isTrue();
    }
}
