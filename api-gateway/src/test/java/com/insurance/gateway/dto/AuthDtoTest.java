package com.insurance.gateway.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthDtoTest {

    @Test
    @DisplayName("AuthRequest: Default constructor, getters and setters")
    void testAuthRequest() {
        AuthRequest req = new AuthRequest();
        req.setUsername("admin");
        req.setPassword("secret");

        assertEquals("admin", req.getUsername());
        assertEquals("secret", req.getPassword());

        AuthRequest req2 = new AuthRequest("user1", "pass123");
        assertEquals("user1", req2.getUsername());
        assertEquals("pass123", req2.getPassword());
    }

    @Test
    @DisplayName("AuthResponse: Constructors, getters and setters")
    void testAuthResponse() {
        AuthResponse resp = new AuthResponse();
        resp.setToken("jwt.token.val");
        resp.setUsername("user1");
        resp.setTokenType("Bearer");

        assertEquals("jwt.token.val", resp.getToken());
        assertEquals("user1", resp.getUsername());
        assertEquals("Bearer", resp.getTokenType());

        AuthResponse resp2 = new AuthResponse("token123", "admin");
        assertEquals("token123", resp2.getToken());
        assertEquals("admin", resp2.getUsername());
        assertEquals("Bearer", resp2.getTokenType());
    }
}

