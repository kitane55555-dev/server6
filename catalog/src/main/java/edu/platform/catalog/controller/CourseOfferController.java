package edu.platform.catalog.controller;

import edu.platform.catalog.CourseOffer;
import edu.platform.catalog.metrics.CatalogMetrics;
import edu.platform.catalog.repository.CourseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/courses")
public class CourseOfferController {

    private final CourseRepository courseRepository;
    private final CatalogMetrics catalogMetrics;

    public CourseOfferController(
            CourseRepository courseRepository,
            CatalogMetrics catalogMetrics) {

        this.courseRepository = courseRepository;
        this.catalogMetrics = catalogMetrics;
    }

    @GetMapping("/{id}/offer")
    public Mono<CourseOffer> getOffer(@PathVariable Long id) {

        return courseRepository.findById(id)
                .map(course -> new CourseOffer(
                        course.getId(),
                        course.getTitle(),
                        course.getDescription(),
                        course.getSummary(),
                        course.getPrice()
                ))
                .switchIfEmpty(
                        Mono.defer(() -> {
                            catalogMetrics.error("get_course_offer");

                            return Mono.error(
                                    new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "Course not found"
                                    )
                            );
                        })
                )
                .doOnSuccess(offer -> {
                    if (offer != null) {
                        catalogMetrics.success("get_course_offer");
                    }
                });
    }
}