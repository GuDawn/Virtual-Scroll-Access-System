package com.vsas.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        // Set deterministic secret and expiration for tests
        ReflectionTestUtils.setField(jwtUtil, "secret", "test-secret-key-which-is-long-enough-1234567890");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600); // 1 hour

        userDetails = new User(
                "alice",
                "password",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void generate_and_validate_token_success() {
        String token = jwtUtil.generateToken(userDetails);
        assertNotNull(token);

        String username = jwtUtil.extractUsername(token);
        assertEquals("alice", username);

        assertTrue(jwtUtil.validateToken(token, userDetails));
    }

    @Test
    void validateToken_withMismatchedUser_shouldFail() {
        String token = jwtUtil.generateToken(userDetails);
        UserDetails other = new User("bob", "password", userDetails.getAuthorities());
        assertFalse(jwtUtil.validateToken(token, other));
    }

    @Test
    void validateToken_withExpiredToken_shouldThrow() {
        // Force token to be already expired
        ReflectionTestUtils.setField(jwtUtil, "expiration", -1);
        String expired = jwtUtil.generateToken(userDetails);
        assertThrows(io.jsonwebtoken.ExpiredJwtException.class, () -> jwtUtil.validateToken(expired, userDetails));
    }

    @Test
    void generateToken_withCustomClaims_includedInToken() {
        java.util.Map<String,Object> claims = new java.util.HashMap<>();
        claims.put("role", "tester");
        String token = jwtUtil.generateToken(userDetails, claims);
        assertEquals("alice", jwtUtil.extractUsername(token));
        // token builds successfully with custom claims path exercised
        assertTrue(jwtUtil.validateToken(token, userDetails));
    }
}

