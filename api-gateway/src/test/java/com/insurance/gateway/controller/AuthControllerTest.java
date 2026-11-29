package com.insurance.gateway.controller;

import com.insurance.gateway.config.JwtUtil;
import com.insurance.gateway.dto.AuthRequest;
import com.insurance.gateway.dto.AuthResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthController authController;

    @Test
    @DisplayName("Login Security: Successful login as admin generates token with ROLE_ADMIN (Positive Scenario)")
    void testLogin_Admin_Success() {
        when(jwtUtil.generateToken(eq("admin"), eq("ROLE_ADMIN"))).thenReturn("mock.admin.jwt.token");

        AuthRequest request = new AuthRequest("admin", "password123");
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody() instanceof AuthResponse);

        AuthResponse authResponse = (AuthResponse) response.getBody();
        assertEquals("mock.admin.jwt.token", authResponse.getToken());
        assertEquals("admin", authResponse.getUsername());
        assertEquals("Bearer", authResponse.getTokenType());

        verify(jwtUtil, times(1)).generateToken("admin", "ROLE_ADMIN");
    }

    @Test
    @DisplayName("Login Security: Successful login as user1 generates token with ROLE_USER (Positive Scenario)")
    void testLogin_User1_Success() {
        when(jwtUtil.generateToken(eq("user1"), eq("ROLE_USER"))).thenReturn("mock.user1.jwt.token");

        AuthRequest request = new AuthRequest("user1", "password123");
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody() instanceof AuthResponse);

        AuthResponse authResponse = (AuthResponse) response.getBody();
        assertEquals("mock.user1.jwt.token", authResponse.getToken());
        assertEquals("user1", authResponse.getUsername());
        assertEquals("Bearer", authResponse.getTokenType());

        verify(jwtUtil, times(1)).generateToken("user1", "ROLE_USER");
    }

    @Test
    @DisplayName("Login Security: Invalid password returns 401 Unauthorized (Negative Scenario)")
    void testLogin_InvalidPassword_ReturnsUnauthorized() {
        AuthRequest request = new AuthRequest("admin", "wrongPassword");
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);

        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) response.getBody();
        assertEquals("Invalid username or password", body.get("error"));

        verify(jwtUtil, never()).generateToken(any(), any());
    }

    @Test
    @DisplayName("Login Security: Unknown username returns 401 Unauthorized (Negative Scenario)")
    void testLogin_UnknownUser_ReturnsUnauthorized() {
        AuthRequest request = new AuthRequest("unknownUser", "password123");
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);

        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) response.getBody();
        assertEquals("Invalid username or password", body.get("error"));

        verify(jwtUtil, never()).generateToken(any(), any());
    }

    @Test
    @DisplayName("Login Security: Null username returns 400 Bad Request (Negative Scenario)")
    void testLogin_NullUsername_ReturnsBadRequest() {
        AuthRequest request = new AuthRequest(null, "password123");
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);

        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) response.getBody();
        assertEquals("Username and password required", body.get("error"));

        verify(jwtUtil, never()).generateToken(any(), any());
    }

    @Test
    @DisplayName("Login Security: Null password returns 400 Bad Request (Negative Scenario)")
    void testLogin_NullPassword_ReturnsBadRequest() {
        AuthRequest request = new AuthRequest("admin", null);
        ResponseEntity<?> response = authController.login(request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);

        @SuppressWarnings("unchecked")
        Map<String, String> body = (Map<String, String>) response.getBody();
        assertEquals("Username and password required", body.get("error"));

        verify(jwtUtil, never()).generateToken(any(), any());
    }
}
