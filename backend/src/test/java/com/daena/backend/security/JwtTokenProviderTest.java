package com.daena.backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtTokenProvider — Unit Tests")
class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    // Must be at least 256 bits (32 chars) for HMAC-SHA256
    private static final String SECRET =
        "test-secret-key-at-least-256-bits-long-for-testing-purposes-only";
    private static final long EXPIRATION = 86_400_000L; // 24 h

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret",     SECRET);
        ReflectionTestUtils.setField(provider, "jwtExpiration", EXPIRATION);
        // No @PostConstruct — JwtTokenProvider derives the key on each call via getSigningKey()
    }

    @Test
    @DisplayName("Generates a non-blank token")
    void generateToken_returnsNonBlankString() {
        String token = provider.generateToken("user@example.com", Set.of("ROLE_USER"));
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("Extracts correct email from token")
    void getEmailFromToken_returnsOriginalEmail() {
        String email = "test@deanaharlande.com";
        String token = provider.generateToken(email, Set.of("ROLE_USER"));
        assertThat(provider.getEmailFromToken(token)).isEqualTo(email);
    }

    @Test
    @DisplayName("Valid fresh token passes validation")
    void validateToken_freshToken_isValid() {
        String token = provider.generateToken("valid@example.com", Set.of("ROLE_USER"));
        assertThat(provider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("Tampered token fails validation")
    void validateToken_tamperedToken_isFalse() {
        String token = provider.generateToken("user@example.com", Set.of("ROLE_USER"));
        String tampered = token.substring(0, token.length() - 4) + "XXXX";
        assertThat(provider.validateToken(tampered)).isFalse();
    }

    @Test
    @DisplayName("Blank string token fails validation")
    void validateToken_blankToken_isFalse() {
        assertThat(provider.validateToken("")).isFalse();
    }

    @Test
    @DisplayName("Expired token fails validation")
    void validateToken_expiredToken_isFalse() {
        JwtTokenProvider shortLived = new JwtTokenProvider();
        ReflectionTestUtils.setField(shortLived, "jwtSecret",     SECRET);
        ReflectionTestUtils.setField(shortLived, "jwtExpiration", -1000L); // already expired
        String token = shortLived.generateToken("user@example.com", Set.of("ROLE_USER"));
        assertThat(shortLived.validateToken(token)).isFalse();
    }

    @Test
    @DisplayName("Token contains the ADMIN role claim")
    void generateToken_adminRole_claimPresent() {
        String token = provider.generateToken("admin@example.com", Set.of("ROLE_ADMIN"));
        // Roles are stored in token — we can read them back
        assertThat(provider.getRolesFromToken(token)).contains("ROLE_ADMIN");
    }
}
