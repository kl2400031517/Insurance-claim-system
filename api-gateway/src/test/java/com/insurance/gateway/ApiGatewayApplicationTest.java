package com.insurance.gateway;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayApplicationTest {

    @Test
    @DisplayName("API Gateway: Application context and security beans load successfully")
    void contextLoads() {
        assertDoesNotThrow(() -> {});
    }
}

