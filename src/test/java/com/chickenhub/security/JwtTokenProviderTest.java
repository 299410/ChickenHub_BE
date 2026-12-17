package com.chickenhub.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private final String secret = "chickenhub-super-secret-key-must-be-at-least-256-bits-long-for-hmac-sha-256";

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(secret, 900000L, 604800000L);
    }

    @Test
    @DisplayName("Sinh JWT Access Token và trích xuất đúng Claims")
    void testGenerateAndExtractClaims() {
        Long userId = 101L;
        String email = "coordinator@chickenhub.vn";
        Long storeId = 5L;
        List<String> roles = List.of("COORDINATOR", "MANAGER");

        String token = tokenProvider.generateAccessToken(userId, email, storeId, roles);

        assertNotNull(token);
        assertTrue(tokenProvider.validateToken(token));
        assertEquals(email, tokenProvider.extractUsername(token));
        assertEquals(userId, tokenProvider.extractUserId(token));
        assertEquals(storeId, tokenProvider.extractStoreId(token));
        assertEquals(roles, tokenProvider.extractRoles(token));
    }

    @Test
    @DisplayName("Token giả mạo hoặc sai chữ ký phải bị từ chối")
    void testInvalidToken() {
        String invalidToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.invalid.payload";
        assertFalse(tokenProvider.validateToken(invalidToken));
    }
}
