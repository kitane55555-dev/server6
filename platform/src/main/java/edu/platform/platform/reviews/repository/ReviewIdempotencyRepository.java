package edu.platform.platform.reviews.repository;

import edu.platform.platform.reviews.ReviewIdempotency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewIdempotencyRepository
        extends JpaRepository<ReviewIdempotency, Long> {

    Optional<ReviewIdempotency> findByIdempotencyKey(
            String idempotencyKey
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO review_idempotency (
                        idempotency_key,
                        review_id
                    )
                    VALUES (
                        :idempotencyKey,
                        :reviewId
                    )
                    ON CONFLICT (idempotency_key)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("idempotencyKey") String idempotencyKey,
            @Param("reviewId") Long reviewId
    );
}