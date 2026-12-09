package edu.platform.enrollment;

import edu.platform.enrollment.controller.EnrollmentController;
import edu.platform.enrollment.dto.CourseOffer;
import edu.platform.enrollment.metrics.EnrollmentMetrics;
import edu.platform.enrollment.service.EnrollmentService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

class EnrollmentControllerTest {

    @Test
    void shouldReturnCourseOffer() {
        EnrollmentService service = new TestEnrollmentService(
                Mono.just(
                        new CourseOffer(
                                3L,
                                "Java Spring Boot",
                                "Spring Boot course",
                                "Learn Spring Boot",
                                new BigDecimal("2500.00")
                        )
                )
        );

        WebTestClient client = createClient(service);

        client.get()
                .uri("/api/enrollment-offers?courseId=3")
                .header("API-Version", "1.0")
                .header("Authorization", "Bearer test-token")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.courseId").isEqualTo(3)
                .jsonPath("$.title").isEqualTo("Java Spring Boot")
                .jsonPath("$.description").isEqualTo("Spring Boot course")
                .jsonPath("$.summary").isEqualTo("Learn Spring Boot")
                .jsonPath("$.price").isEqualTo(2500.00);
    }

    @Test
    void shouldReturnNotFoundWhenCourseDoesNotExist() {
        EnrollmentService service = new TestEnrollmentService(
                Mono.error(
                        new ResponseStatusException(
                                NOT_FOUND,
                                "Course not found"
                        )
                )
        );

        WebTestClient client = createClient(service);

        client.get()
                .uri("/api/enrollment-offers?courseId=99999")
                .header("API-Version", "1.0")
                .header("Authorization", "Bearer test-token")
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldReturnServiceUnavailableWhenCatalogIsDown() {
        EnrollmentService service = new TestEnrollmentService(
                Mono.error(
                        new ResponseStatusException(
                                SERVICE_UNAVAILABLE,
                                "Catalog service is unavailable"
                        )
                )
        );

        WebTestClient client = createClient(service);

        client.get()
                .uri("/api/enrollment-offers?courseId=3")
                .header("API-Version", "1.0")
                .header("Authorization", "Bearer test-token")
                .exchange()
                .expectStatus().isEqualTo(503);
    }

    private WebTestClient createClient(EnrollmentService service) {
        EnrollmentMetrics metrics =
                new EnrollmentMetrics(new SimpleMeterRegistry());

        return WebTestClient.bindToController(
                new EnrollmentController(service, metrics)
        ).build();
    }

    private static class TestEnrollmentService extends EnrollmentService {

        private final Mono<CourseOffer> result;

        TestEnrollmentService(Mono<CourseOffer> result) {
            super(
                    WebClient.builder().build(),
                    WebClient.builder().build()
            );
            this.result = result;
        }

        @Override
        public Mono<CourseOffer> getEnrollmentOffer(
                Long courseId,
                String authorizationHeader,
                String apiVersion) {
            return result;
        }
    }
}