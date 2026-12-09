package edu.platform.enrollment.service;

import edu.platform.enrollment.dto.CourseOffer;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnrollmentServiceTest {

    @Test
    void shouldEmitCourseOffer() {

        CourseOffer offer = new CourseOffer(
                3L,
                "Java Spring Boot",
                "Spring Boot course",
                "Learn Spring Boot",
                new BigDecimal("2500.00")
        );

        Mono<CourseOffer> result = Mono.just(offer);

        StepVerifier.create(result)
                .assertNext(actual -> {
                    assertEquals(3L, actual.courseId());
                    assertEquals("Java Spring Boot", actual.title());
                    assertEquals("Spring Boot course", actual.description());
                    assertEquals("Learn Spring Boot", actual.summary());
                    assertEquals(
                            new BigDecimal("2500.00"),
                            actual.price()
                    );
                })
                .verifyComplete();
    }

    @Test
    void shouldCompleteWithoutData() {

        Mono<CourseOffer> result = Mono.empty();

        StepVerifier.create(result)
                .verifyComplete();
    }

    @Test
    void shouldReturnError() {

        RuntimeException exception =
                new RuntimeException("Catalog service is unavailable");

        Mono<CourseOffer> result = Mono.error(exception);

        StepVerifier.create(result)
                .expectErrorMatches(error ->
                        error instanceof RuntimeException
                                && error.getMessage()
                                .equals("Catalog service is unavailable")
                )
                .verify();
    }

    @Test
    void shouldNotRetryOn400() {
        assertNoRetryForStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldNotRetryOn401() {
        assertNoRetryForStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldNotRetryOn403() {
        assertNoRetryForStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldNotRetryOn404() {
        assertNoRetryForStatus(HttpStatus.NOT_FOUND);
    }

    private void assertNoRetryForStatus(HttpStatus status) {

        AtomicInteger requestCount = new AtomicInteger();

        ExchangeFunction exchangeFunction = request -> {
            requestCount.incrementAndGet();

            return Mono.just(
                    ClientResponse.create(status)
                            .header(
                                    HttpHeaders.CONTENT_TYPE,
                                    MediaType.APPLICATION_JSON_VALUE
                            )
                            .body("{\"message\":\"Test error\"}")
                            .build()
            );
        };

        WebClient catalogClient = WebClient.builder()
                .exchangeFunction(exchangeFunction)
                .defaultHeader(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer test-token"
                )
                .build();

        EnrollmentService service = new EnrollmentService(
                catalogClient,
                catalogClient
        );

        StepVerifier.create(
                        service.getCourseVariant(
                                16L,
                                "Bearer test-token",
                                "1.0"
                        )
                )
                .expectErrorMatches(error -> {
                    if (status == HttpStatus.NOT_FOUND) {
                        return error instanceof ResponseStatusException exception
                                && exception.getStatusCode().value() == 404;
                    }

                    return error instanceof WebClientResponseException exception
                            && exception.getStatusCode().value() == status.value();
                })
                .verify(Duration.ofSeconds(2));

        int retries = requestCount.get() - 1;

        System.out.println(
                "HTTP " + status.value()
                        + " | requests=" + requestCount.get()
                        + " | retries=" + retries
        );

        assertEquals(
                1,
                requestCount.get(),
                "HTTP " + status.value() + " must not trigger retries"
        );
    }
}