package com.insurance.gateway.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private static final String TEST_SECRET = "InsuranceClaimSystemSuperSecretKeyWithMinimum256BitsLengthForJWTSigning123456";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", TEST_SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L); // 1 hour
    }

    @Test
    @DisplayName("JWT Security: Generate token for admin with ROLE_ADMIN")
    void testGenerateToken_Admin() {
        String token = jwtUtil.generateToken("admin", "ROLE_ADMIN");

        assertNotNull(token);
        assertFalse(token.isEmpty());

        Claims claims = jwtUtil.validateToken(token);
        assertEquals("admin", claims.getSubject());
        assertEquals("ROLE_ADMIN", claims.get("role", String.class));
        assertNotNull(claims.getExpiration());
        assertTrue(claims.getExpiration().after(new Date()));
    }

    @Test
    @DisplayName("JWT Security: Generate token for user1 with ROLE_USER")
    void testGenerateToken_User() {
        String token = jwtUtil.generateToken("user1", "ROLE_USER");

        assertNotNull(token);
        Claims claims = jwtUtil.validateToken(token);
        assertEquals("user1", claims.getSubject());
        assertEquals("ROLE_USER", claims.get("role", String.class));
    }

    @Test
    @DisplayName("JWT Security: Validate valid token succeeds and is not expired")
    void testValidateToken_Valid() {
        String token = jwtUtil.generateToken("testUser", "ROLE_USER");
        Claims claims = jwtUtil.validateToken(token);

        assertNotNull(claims);
        assertEquals("testUser", claims.getSubject());
        assertFalse(jwtUtil.isTokenExpired(claims));
    }

    @Test
    @DisplayName("JWT Security: Tampered or manipulated token is rejected with Exception")
    void testValidateToken_Tampered_ThrowsException() {
        String token = jwtUtil.generateToken("admin", "ROLE_ADMIN");
        String tamperedToken = token + "xyzManipulated";

        assertThrows(Exception.class, () -> jwtUtil.validateToken(tamperedToken));
    }

    @Test
    @DisplayName("JWT Security: Expired token is detected and rejected")
    void testExpiredToken() {
        // Set expirationMs to negative value to generate an already expired token
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", -5000L);
        String expiredToken = jwtUtil.generateToken("expiredUser", "ROLE_USER");

        assertThrows(Exception.class, () -> {
            jwtUtil.validateToken(expiredToken);
        });
    }

    @Test
    @DisplayName("JWT Security: isTokenExpired correctly evaluates expiration date")
    void testIsTokenExpired_Evaluation() {
        String token = jwtUtil.generateToken("user1", "ROLE_USER");
        Claims claims = jwtUtil.validateToken(token);

        assertFalse(jwtUtil.isTokenExpired(claims));
    }
}
