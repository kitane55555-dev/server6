package edu.platform.enrollment.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ApiError>> handleResponseStatusException(
            ResponseStatusException exception) {

        if (exception.getStatusCode().value() == 404) {
            return Mono.just(
                    ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body(new ApiError(
                                    "COURSE_NOT_FOUND",
                                    "Course not found"
                            ))
            );
        }

        if (exception.getStatusCode().value() == 503) {
            return Mono.just(
                    ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                            .body(new ApiError(
                                    "CATALOG_UNAVAILABLE",
                                    "Catalog service is unavailable"
                            ))
            );
        }

        return Mono.just(
                ResponseEntity.status(exception.getStatusCode())
                        .body(new ApiError(
                                "REQUEST_ERROR",
                                exception.getReason() != null
                                        ? exception.getReason()
                                        : "Request failed"
                        ))
        );
    }

    @ExceptionHandler(WebClientRequestException.class)
    public Mono<ResponseEntity<ApiError>> handleWebClientRequestException(
            WebClientRequestException exception) {

        return Mono.just(
                ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(new ApiError(
                                "CATALOG_UNAVAILABLE",
                                "Catalog service is unavailable"
                        ))
        );
    }
}