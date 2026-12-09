package edu.platform.platform.reviews.controller;

import edu.platform.platform.reviews.Review;
import edu.platform.platform.reviews.dto.ReviewRequest;
import edu.platform.platform.reviews.metrics.ReviewMetrics;
import edu.platform.platform.reviews.messaging.ReviewEventPublisher;
import edu.platform.platform.reviews.service.ReviewService;
import edu.platform.platform.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserService userService;
    private final ReviewMetrics reviewMetrics;
    private final ReviewEventPublisher reviewEventPublisher;

    public ReviewController(
            ReviewService reviewService,
            UserService userService,
            ReviewMetrics reviewMetrics,
            ReviewEventPublisher reviewEventPublisher) {

        this.reviewService = reviewService;
        this.userService = userService;
        this.reviewMetrics = reviewMetrics;
        this.reviewEventPublisher = reviewEventPublisher;
    }

    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Review>> getReviewsByCourse(
            @PathVariable Long courseId) {

        return ResponseEntity.ok(
                reviewService.getReviewsByCourseId(courseId)
        );
    }

    @GetMapping("/course/{courseId}/average")
    public ResponseEntity<Double> getAverageRating(
            @PathVariable Long courseId) {

        return ResponseEntity.ok(
                reviewService.getAverageRating(courseId)
        );
    }

    @PostMapping
    public ResponseEntity<Review> createReview(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody ReviewRequest request,
            Authentication authentication) {

        Long userId = userService
                .findUserInfoByEmail(authentication.getName())
                .id();

        Review review = new Review();
        review.setCourseId(request.getCourseId());
        review.setUserId(userId);
        review.setRating(request.getRating());
        review.setBody(request.getBody());

        ReviewService.CreateReviewResult result =
                reviewService.createReview(
                        review,
                        idempotencyKey
                );

        if (result.created()) {
            reviewEventPublisher.publish(result.review());
            reviewMetrics.success("create_review");

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(result.review());
        }

        return ResponseEntity
                .ok(result.review());
    }
}