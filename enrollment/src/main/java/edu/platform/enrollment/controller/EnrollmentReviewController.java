
package edu.platform.enrollment.controller;

import edu.platform.enrollment.metrics.EnrollmentMetrics;
import edu.platform.enrollment.service.EnrollmentService;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api")
public class EnrollmentReviewController {

    private final EnrollmentService enrollmentService;
    private final EnrollmentMetrics enrollmentMetrics;

    public EnrollmentReviewController(
            EnrollmentService enrollmentService,
            EnrollmentMetrics enrollmentMetrics) {

        this.enrollmentService = enrollmentService;
        this.enrollmentMetrics = enrollmentMetrics;
    }

    @GetMapping("/enrollment-course-reviews")
    public Mono<EnrollmentService.EnrollmentCourseReviewsResponse> getCourseReviews(
            @RequestParam Long courseId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {

        return enrollmentService
                .getCourseReviews(courseId, authorization)
                .doOnSuccess(response -> {
                    if (response != null) {
                        enrollmentMetrics.success("get_course_reviews");
                    }
                })
                .doOnError(error ->
                        enrollmentMetrics.error("get_course_reviews")
                );
    }

    @GetMapping("/enrollment-reviews/count")
    public Mono<EnrollmentService.ReviewCountResponse> getReviewCounts() {

        return enrollmentService
                .getReviewCounts()
                .doOnSuccess(response -> {
                    if (response != null) {
                        enrollmentMetrics.success("get_review_counts");
                    }
                })
                .doOnError(error ->
                        enrollmentMetrics.error("get_review_counts")
                );
    }
}
