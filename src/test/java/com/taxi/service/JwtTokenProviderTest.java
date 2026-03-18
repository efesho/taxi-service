package com.taxi.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.taxi.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(tokenProvider, "jwtSecret",
            "TestSecretKeyThatIsAtLeast256BitsLongForHMACSHA256SecurityTesting!");
        ReflectionTestUtils.setField(tokenProvider, "jwtExpiration", 3600000L);
    }

    @Test
    @DisplayName("generateToken: produces non-null, non-empty JWT string")
    void generateToken_returnsNonEmptyToken() {
        String token = tokenProvider.generateToken("user@test.com");

        assertThat(token).isNotBlank();
        assertThat(token.split("\\.")).hasSize(3); // header.payload.signature
    }

    @Test
    @DisplayName("getEmailFromToken: correctly extracts subject")
    void getEmailFromToken_returnsCorrectEmail() {
        String email = "user@test.com";
        String token = tokenProvider.generateToken(email);

        assertThat(tokenProvider.getEmailFromToken(token)).isEqualTo(email);
    }

    @Test
    @DisplayName("validateToken: valid token returns true")
    void validateToken_validToken_returnsTrue() {
        String token = tokenProvider.generateToken("test@example.com");
        assertThat(tokenProvider.validateToken(token)).isTrue();
    }

    @Test
    @DisplayName("validateToken: tampered token returns false")
    void validateToken_tamperedToken_returnsFalse() {
        String token = tokenProvider.generateToken("test@example.com");
        String tampered = token + "tampered";

        assertThat(tokenProvider.validateToken(tampered)).isFalse();
    }

    @Test
    @DisplayName("validateToken: expired token returns false")
    void validateToken_expiredToken_returnsFalse() {
        JwtTokenProvider expiredProvider = new JwtTokenProvider();
        ReflectionTestUtils.setField(expiredProvider, "jwtSecret",
            "TestSecretKeyThatIsAtLeast256BitsLongForHMACSHA256SecurityTesting!");
        ReflectionTestUtils.setField(expiredProvider, "jwtExpiration", -1000L); // already expired

        String token = expiredProvider.generateToken("test@example.com");
        assertThat(expiredProvider.validateToken(token)).isFalse();
    }

    @Test
    @DisplayName("validateToken: blank string returns false")
    void validateToken_blankString_returnsFalse() {
        assertThat(tokenProvider.validateToken("")).isFalse();
        assertThat(tokenProvider.validateToken("not.a.token")).isFalse();
    }

    @Test
    @DisplayName("generateToken: different emails produce different tokens")
    void generateToken_differentEmails_differentTokens() {
        String t1 = tokenProvider.generateToken("a@test.com");
        String t2 = tokenProvider.generateToken("b@test.com");

        assertThat(t1).isNotEqualTo(t2);
    }
}
