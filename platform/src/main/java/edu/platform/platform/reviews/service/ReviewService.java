package edu.platform.platform.reviews.service;

import edu.platform.platform.reviews.Review;
import edu.platform.platform.reviews.ReviewIdempotency;
import edu.platform.platform.reviews.repository.ReviewIdempotencyRepository;
import edu.platform.platform.reviews.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReviewIdempotencyRepository reviewIdempotencyRepository;

    public ReviewService(
            ReviewRepository reviewRepository,
            ReviewIdempotencyRepository reviewIdempotencyRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.reviewIdempotencyRepository = reviewIdempotencyRepository;
    }

    @Transactional
    public CreateReviewResult createReview(
            Review review,
            String idempotencyKey
    ) {
        if (review.getCourseId() == null) {
            throw new IllegalArgumentException("Course ID is required");
        }

        if (review.getUserId() == null) {
            throw new IllegalArgumentException("User ID is required");
        }

        if (review.getRating() == null
                || review.getRating() < 1
                || review.getRating() > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5"
            );
        }

        if (review.getBody() == null
                || review.getBody().isBlank()) {
            throw new IllegalArgumentException(
                    "Review body is required"
            );
        }

        if (idempotencyKey == null
                || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency-Key is required"
            );
        }

        ReviewIdempotency existing =
                reviewIdempotencyRepository
                        .findByIdempotencyKey(idempotencyKey)
                        .orElse(null);

        if (existing != null) {
            Review existingReview =
                    reviewRepository.findById(existing.getReviewId())
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Idempotent review not found"
                                    )
                            );

            return new CreateReviewResult(
                    existingReview,
                    false
            );
        }

        Review savedReview = reviewRepository.save(review);

        int inserted =
                reviewIdempotencyRepository.insertIfAbsent(
                        idempotencyKey,
                        savedReview.getId()
                );

        if (inserted == 0) {
            ReviewIdempotency concurrent =
                    reviewIdempotencyRepository
                            .findByIdempotencyKey(idempotencyKey)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Idempotency record not found"
                                    )
                            );

            Review existingReview =
                    reviewRepository.findById(
                            concurrent.getReviewId()
                    ).orElseThrow(() ->
                            new IllegalStateException(
                                    "Idempotent review not found"
                            )
                    );

            return new CreateReviewResult(
                    existingReview,
                    false
            );
        }

        return new CreateReviewResult(
                savedReview,
                true
        );
    }

    @Transactional(readOnly = true)
    public List<Review> getAllReviews() {
        return reviewRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Review> getReviewsByCourseId(Long courseId) {
        return reviewRepository.findByCourseId(courseId);
    }

    @Transactional(readOnly = true)
    public Double getAverageRating(Long courseId) {
        return reviewRepository.findAverageRatingByCourseId(courseId);
    }

    public record CreateReviewResult(
            Review review,
            boolean created
    ) {
    }
}