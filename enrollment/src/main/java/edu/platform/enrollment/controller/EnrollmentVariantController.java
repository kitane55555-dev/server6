package edu.platform.enrollment.controller;

import edu.platform.enrollment.metrics.EnrollmentMetrics;
import edu.platform.enrollment.service.EnrollmentService;
import edu.platform.enrollment.variant.CourseVariant;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
public class EnrollmentVariantController {

    private final EnrollmentService enrollmentService;
    private final EnrollmentMetrics enrollmentMetrics;

    public EnrollmentVariantController(
            EnrollmentService enrollmentService,
            EnrollmentMetrics enrollmentMetrics) {

        this.enrollmentService = enrollmentService;
        this.enrollmentMetrics = enrollmentMetrics;
    }

    @GetMapping("/enrollment-variants")
    public Mono<CourseVariant> getCourseVariant(
            @RequestParam Long courseId,
            ServerHttpRequest request) {

        String authorization =
                request.getHeaders().getFirst("Authorization");

        return enrollmentService
                .getCourseVariant(courseId, authorization)
                .doOnSuccess(variant -> {
                    if (variant != null) {
                        enrollmentMetrics.success(
                                "get_enrollment_variant"
                        );
                    }
                })
                .doOnError(error ->
                        enrollmentMetrics.error(
                                "get_enrollment_variant"
                        )
                );
    }
}