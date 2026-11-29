package com.insurance.eureka;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EurekaServerApplicationTest {

    @Test
    @DisplayName("Eureka Server: Application context loads successfully with Eureka Server running")
    void contextLoads() {
        assertNotNull(EurekaServerApplication.class);
    }
}
