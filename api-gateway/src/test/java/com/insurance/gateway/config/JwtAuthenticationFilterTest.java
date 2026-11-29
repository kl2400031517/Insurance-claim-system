package com.insurance.gateway.config;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private GatewayFilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        lenient().when(filterChain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("Security Filter: Open endpoint /api/v1/auth/login passes without JWT")
    void testFilter_OpenEndpoint_Login() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, times(1)).filter(any());
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Open endpoint /actuator passes without JWT")
    void testFilter_OpenEndpoint_Actuator() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/actuator/health").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, times(1)).filter(any());
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Protected endpoint without Authorization header rejected with 401 Unauthorized")
    void testFilter_MissingAuthorizationHeader_Returns401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/policies/37").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, never()).filter(any());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Invalid Authorization header prefix rejected with 401 Unauthorized")
    void testFilter_InvalidAuthorizationFormat_Returns401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/claims/1")
                .header(HttpHeaders.AUTHORIZATION, "Basic invalidformat")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, never()).filter(any());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Expired JWT token rejected with 401 Unauthorized")
    void testFilter_ExpiredJwt_Returns401() {
        String token = "expired.jwt.token";
        Claims mockClaims = mock(Claims.class);

        when(jwtUtil.validateToken(token)).thenReturn(mockClaims);
        when(jwtUtil.isTokenExpired(mockClaims)).thenReturn(true);

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/settlements/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, never()).filter(any());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Manipulated/invalid JWT token rejected with 401 Unauthorized")
    void testFilter_ManipulatedJwt_Returns401() {
        String token = "tampered.jwt.token";
        when(jwtUtil.validateToken(token)).thenThrow(new RuntimeException("Signature calculation error"));

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/policies")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, never()).filter(any());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Valid JWT token accepted and propagates X-Auth headers downstream")
    void testFilter_ValidJwt_PropagatesHeaders() {
        String token = "valid.jwt.token";
        Claims mockClaims = mock(Claims.class);
        when(mockClaims.getSubject()).thenReturn("admin");
        when(mockClaims.get("role", String.class)).thenReturn("ROLE_ADMIN");

        when(jwtUtil.validateToken(token)).thenReturn(mockClaims);
        when(jwtUtil.isTokenExpired(mockClaims)).thenReturn(false);

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/policies/37")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        Mono<Void> result = filter.filter(exchange, filterChain);
        result.block();

        verify(filterChain, times(1)).filter(argThat(ex -> {
            HttpHeaders headers = ex.getRequest().getHeaders();
            return "admin".equals(headers.getFirst("X-Auth-User")) &&
                    "ROLE_ADMIN".equals(headers.getFirst("X-Auth-Role"));
        }));
        assertNull(exchange.getResponse().getStatusCode());
    }

    @Test
    @DisplayName("Security Filter: Priority ordering returns -1")
    void testFilter_GetOrder() {
        assertEquals(-1, filter.getOrder());
    }
}
