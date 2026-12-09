package edu.platform.reviewconsumer.repository;

import edu.platform.reviewconsumer.entity.ReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository
        extends JpaRepository<ReviewEntity, Long> {

    Optional<ReviewEntity> findByReviewId(Long reviewId);
}