package com.careerlink.apigateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JwtFilterTest {

    private static final String SECRET = "CareerLinkDemoSecretKeyMustBeAtLeast32BytesLong!";
    private final JwtFilter filter = new JwtFilter(SECRET);

    @Test
    void authEndpointsBypassJwtValidation() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> called = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            called.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(called.get());
    }

    @Test
    void protectedEndpointWithoutTokenReturnsUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/jobs").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void validJwtPropagatesVerifiedHeadersAndStripsSpoofedHeaders() {
        String token = Jwts.builder()
                .subject("alice@example.com")
                .claim("role", "RECRUITER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest.get("/api/jobs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-User-Email", "spoofed@evil.com")
                .header("X-User-Role", "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        filter.filter(exchange, ex -> {
            forwarded.set(ex);
            return Mono.empty();
        }).block();

        assertNotNull(forwarded.get());
        assertEquals("alice@example.com", forwarded.get().getRequest().getHeaders().getFirst("X-User-Email"));
        assertEquals("RECRUITER", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }
}
