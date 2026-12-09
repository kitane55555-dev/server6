package edu.platform.enrollment.service;

import edu.platform.enrollment.client.CatalogClient;

import edu.platform.enrollment.dto.CourseOffer;
import edu.platform.enrollment.variant.CourseVariant;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeoutException;

@Service
public class EnrollmentService {

    private final CatalogClient catalogClient;
    private final WebClient platformWebClient;
    private final CircuitBreaker catalogCircuitBreaker;
    private final Bulkhead catalogBulkhead;

    @Autowired
    public EnrollmentService(
            CatalogClient catalogClient,
            @Qualifier("platformWebClient") WebClient platformWebClient,
            CircuitBreaker catalogCircuitBreaker,
            Bulkhead catalogBulkhead) {

        this.catalogClient = catalogClient;
        this.platformWebClient = platformWebClient;
        this.catalogCircuitBreaker = catalogCircuitBreaker;
        this.catalogBulkhead = catalogBulkhead;
    }

    public EnrollmentService(
            WebClient catalogWebClient,
            WebClient platformWebClient) {

        this(
                createTestCatalogClient(catalogWebClient),
                platformWebClient,
                CircuitBreaker.ofDefaults("catalog-test"),
                Bulkhead.ofDefaults("catalog-test")
        );
    }

    private static CatalogClient createTestCatalogClient(
            WebClient catalogWebClient) {

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory
                        .builderFor(
                                WebClientAdapter.create(catalogWebClient)
                        )
                        .build();

        return factory.createClient(CatalogClient.class);
    }
    public Mono<CourseOffer> getEnrollmentOffer(Long courseId) {
        return getEnrollmentOffer(courseId, null, "1.0");
    }

    public Mono<CourseOffer> getEnrollmentOffer(
            Long courseId,
            String authorizationHeader) {

        return getEnrollmentOffer(
                courseId,
                authorizationHeader,
                "1.0"
        );
    }

    public Mono<CourseOffer> getEnrollmentOffer(
            Long courseId,
            String authorizationHeader,
            String apiVersion) {

        return withCatalogResilience(
                catalogClient.getCourseOffer(
                        courseId,
                        authorizationHeader,
                        apiVersion
                )
        ).onErrorMap(
                WebClientResponseException.NotFound.class,
                error -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Course not found"
                )
        );
    }
    public Mono<CourseVariant> getCourseVariant(Long courseId) {
        return getCourseVariant(courseId, null, "1.0");
    }

    public Mono<CourseVariant> getCourseVariant(
            Long courseId,
            String authorizationHeader) {

        return getCourseVariant(
                courseId,
                authorizationHeader,
                "1.0"
        );
    }

    public Mono<CourseVariant> getCourseVariant(
            Long courseId,
            String authorizationHeader,
            String apiVersion) {

        return withCatalogResilience(
                catalogClient.getCourseVariant(
                        courseId,
                        authorizationHeader,
                        apiVersion
                )
        ).onErrorMap(
                WebClientResponseException.NotFound.class,
                error -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Course variant not found"
                )
        );
    }

    public Mono<EnrollmentCourseReviewsResponse> getCourseReviews(
            Long courseId,
            String authorizationHeader) {

        Mono<CourseOffer> courseMono = getEnrollmentOffer(
                courseId,
                authorizationHeader,
                "1.0"
        );

        Mono<List<ReviewResponse>> reviewsMono = platformWebClient
                .get()
                .uri("/api/reviews/course/{id}", courseId)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<>() {});

        Mono<Double> averageMono = platformWebClient
                .get()
                .uri("/api/reviews/course/{id}/average", courseId)
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .bodyToMono(Double.class);

        return Mono.zip(courseMono, reviewsMono, averageMono)
                .map(result -> new EnrollmentCourseReviewsResponse(
                        result.getT1().courseId(),
                        result.getT1().title(),
                        result.getT1().description(),
                        result.getT1().summary(),
                        result.getT3(),
                        result.getT2()
                ))
                .onErrorMap(
                        WebClientRequestException.class,
                        exception -> new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "A dependent service is unavailable",
                                exception
                        )
                );
    }

    public Mono<ReviewCountResponse> getReviewCounts() {

        Mono<Double> successMono = getReviewMetric("success");
        Mono<Double> errorMono = getReviewMetric("error");

        return Mono.zip(successMono, errorMono)
                .map(result -> new ReviewCountResponse(
                        result.getT1(),
                        result.getT2(),
                        result.getT1() + result.getT2()
                ))
                .onErrorMap(
                        WebClientRequestException.class,
                        exception -> new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Platform service is unavailable",
                                exception
                        )
                );
    }

    private <T> Mono<T> withCatalogResilience(Mono<T> request) {

        return request
                .timeout(Duration.ofMillis(400))
                .retryWhen(
                        Retry.backoff(2, Duration.ofMillis(100))
                                .maxBackoff(Duration.ofMillis(200))
                                .jitter(0)
                                .doBeforeRetry(signal -> {
                                    long delayMs =
                                            100L *
                                                    (1L << signal.totalRetries());

                                    System.out.println(
                                            "CATALOG RETRY #" +
                                                    (signal.totalRetries() + 1) +
                                                    " delay=" +
                                                    delayMs +
                                                    "ms" +
                                                    " at=" +
                                                    java.time.Instant.now() +
                                                    " cause=" +
                                                    signal.failure()
                                                            .getClass()
                                                            .getSimpleName()
                                    );
                                })
                                .filter(error ->
                                        error instanceof WebClientRequestException
                                                || error instanceof TimeoutException
                                                || (
                                                error instanceof WebClientResponseException ex
                                                        && ex.getStatusCode()
                                                        .value() == 503
                                        )
                                )
                                .onRetryExhaustedThrow(
                                        (spec, signal) -> signal.failure()
                                )
                )
                .timeout(Duration.ofSeconds(1))
                .transformDeferred(
                        CircuitBreakerOperator.of(catalogCircuitBreaker)
                )
                .transformDeferred(
                        BulkheadOperator.of(catalogBulkhead)
                )
                .onErrorMap(
                        error ->
                                error instanceof WebClientRequestException
                                        || error instanceof TimeoutException
                                        || error instanceof CallNotPermittedException
                                        || error instanceof BulkheadFullException,
                        error -> new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Catalog service is unavailable",
                                error
                        )
                );
    }

    private Mono<Double> getReviewMetric(String result) {

        return platformWebClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/actuator/metrics/reviews.requests")
                        .queryParam("tag", "operation:create_review")
                        .queryParam("tag", "result:" + result)
                        .build())
                .retrieve()
                .bodyToMono(MetricResponse.class)
                .map(metric -> metric.measurements().stream()
                        .filter(measurement ->
                                "COUNT".equals(measurement.statistic()))
                        .mapToDouble(Measurement::value)
                        .findFirst()
                        .orElse(0.0))
                .onErrorResume(
                        WebClientResponseException.NotFound.class,
                        exception -> Mono.just(0.0)
                );
    }

    public record ReviewResponse(
            Long id,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {}

    public record EnrollmentCourseReviewsResponse(
            Long courseId,
            String title,
            String description,
            String summary,
            Double averageRating,
            List<ReviewResponse> reviews
    ) {}

    public record ReviewCountResponse(
            double success,
            double error,
            double total
    ) {}

    private record MetricResponse(
            List<Measurement> measurements
    ) {}

    private record Measurement(
            String statistic,
            double value
    ) {}
}