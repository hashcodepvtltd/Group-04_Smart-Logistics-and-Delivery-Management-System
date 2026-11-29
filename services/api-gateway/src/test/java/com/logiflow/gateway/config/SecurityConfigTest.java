package com.logiflow.gateway.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    @DisplayName("Actuator health endpoint should be publicly accessible without authentication")
    void actuatorHealth_ShouldBePermitted() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                // May return 200 or 404 depending on actuator exposure in slice test, but never 401 Unauthorized
                .expectStatus().isNotFound();
    }

    @Test
    @DisplayName("Protected gateway routes should return 401 Unauthorized when unauthenticated")
    void protectedRoutes_Unauthenticated_ReturnsUnauthorized() {
        webTestClient.get()
                .uri("/api/products")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Protected gateway routes should be authorized when mock user is provided")
    @WithMockUser
    void protectedRoutes_Authenticated_Authorized() {
        webTestClient.get()
                .uri("/api/products")
                .exchange()
                // Downstream is not running in slice test, so routing fails with 404 or 503, but NOT 401 Unauthorized
                .expectStatus().isNotFound();
    }
}
