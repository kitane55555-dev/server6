package edu.platform.enrollment.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtAuthenticationWebFilter implements WebFilter {

    private static final String SECRET =
            "my-super-secret-key-for-platform-jwt-2026-very-long";

    private static final String ISSUER = "platform";
    private static final String AUDIENCE = "platform-api";

    private final SecretKey key =
            Keys.hmacShaKeyFor(
                    SECRET.getBytes(StandardCharsets.UTF_8)
            );

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            WebFilterChain chain) {

        String path =
                exchange.getRequest()
                        .getURI()
                        .getPath();

        if (path.startsWith("/actuator/")) {
            return chain.filter(exchange);
        }

        return validate(
                exchange.getRequest()
                        .getHeaders()
                        .getFirst("Authorization")
        )
        .flatMap(valid -> {

            if (valid) {
                return chain.filter(exchange);
            }

            exchange.getResponse()
                    .setStatusCode(HttpStatus.UNAUTHORIZED);

            return exchange.getResponse().setComplete();
        });
    }

    private Mono<Boolean> validate(String header) {

        if (header == null || !header.startsWith("Bearer ")) {
            return Mono.just(false);
        }

        String token = header.substring(7);

        try {
            Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .requireAudience(AUDIENCE)
                    .build()
                    .parseSignedClaims(token);

            return Mono.just(true);

        } catch (Exception exception) {
            return Mono.just(false);
        }
    }
}