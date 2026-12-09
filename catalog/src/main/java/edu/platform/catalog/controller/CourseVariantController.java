package edu.platform.catalog.controller;

import edu.platform.catalog.metrics.CatalogMetrics;
import edu.platform.catalog.variant.CourseVariantResponse;
import edu.platform.catalog.variant.ReviewData;
import edu.platform.catalog.variant.repository.CourseVariantRepository;
import edu.platform.catalog.variant.repository.ReviewDataRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/courses")
public class CourseVariantController {

    private final CourseVariantRepository courseVariantRepository;
    private final ReviewDataRepository reviewDataRepository;
    private final CatalogMetrics catalogMetrics;

    @Value("${catalog.demo503.enabled:false}")
    private boolean demo503Enabled;

    @Value("${catalog.demo.variant503.enabled:false}")
    private boolean demoVariant503Enabled;

    private final AtomicInteger test503Attempts = new AtomicInteger(0);

    public CourseVariantController(
            CourseVariantRepository courseVariantRepository,
            ReviewDataRepository reviewDataRepository,
            CatalogMetrics catalogMetrics) {

        this.courseVariantRepository = courseVariantRepository;
        this.reviewDataRepository = reviewDataRepository;
        this.catalogMetrics = catalogMetrics;
    }

    @GetMapping("/{id}/variant")
    public Mono<CourseVariantResponse> getVariant(
            @PathVariable Long id) {

        if (demoVariant503Enabled) {
            System.out.println(
                    "DEMO VARIANT HTTP 503: courseId=" + id
            );

            return Mono.error(
                    new ResponseStatusException(
                            HttpStatus.SERVICE_UNAVAILABLE,
                            "Variant service unavailable (demo)"
                    )
            );
        }

        if (demo503Enabled) {
            int attempt = test503Attempts.incrementAndGet();

            if (attempt <= 2) {
                System.out.println(
                        "DEMO HTTP 503: attempt " + attempt
                );

                return Mono.error(
                        new ResponseStatusException(
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "Temporary service unavailable (demo)"
                        )
                );
            }

            System.out.println(
                    "DEMO HTTP 503: attempt " + attempt + " SUCCESS"
            );
        }

        return courseVariantRepository.findByCourseId(id)
                .switchIfEmpty(Mono.defer(() -> {
                    catalogMetrics.error("get_course_variant");

                    return Mono.error(
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Course variant not found"
                            )
                    );
                }))
                .flatMap(variant ->
                        reviewDataRepository.findByCourseId(id)
                                .collectList()
                                .map(reviews -> {

                                    double averageRating = reviews.stream()
                                            .map(ReviewData::getRating)
                                            .filter(rating -> rating != null)
                                            .mapToInt(Integer::intValue)
                                            .average()
                                            .orElse(0.0);

                                    return new CourseVariantResponse(
                                            variant.getCourseId(),
                                            variant.getVariantName(),
                                            variant.getDescription(),
                                            averageRating,
                                            reviews
                                    );
                                })
                )
                .doOnSuccess(response -> {
                    if (response != null) {
                        catalogMetrics.success("get_course_variant");
                    }
                });
    }
}