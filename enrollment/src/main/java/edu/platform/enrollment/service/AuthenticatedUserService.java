
package edu.platform.enrollment.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Service
public class AuthenticatedUserService {

    private final WebClient platformWebClient;

    public AuthenticatedUserService(
            @Qualifier("platformWebClient") WebClient platformWebClient) {
        this.platformWebClient = platformWebClient;
    }

    public Mono<CurrentUser> getCurrentUser(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Bearer token is required"
            ));
        }

        return platformWebClient.get()
                .uri("/api/users/me")
                .header("Authorization", authorization)
                .retrieve()
                .bodyToMono(CurrentUser.class)
                .onErrorMap(
                        org.springframework.web.reactive.function.client.WebClientResponseException.class,
                        ex -> new ResponseStatusException(
                                ex.getStatusCode(),
                                "Unable to authenticate user through Platform"
                        )
                );
    }

    public record CurrentUser(
            Long id,
            String email,
            String fullName,
            String role
    ) {
    }
}
