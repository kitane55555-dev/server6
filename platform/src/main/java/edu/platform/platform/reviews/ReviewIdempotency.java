package edu.platform.platform.reviews;

import jakarta.persistence.*;

@Entity
@Table(
        name = "review_idempotency",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_review_idempotency_key",
                        columnNames = "idempotency_key"
                )
        }
)
public class ReviewIdempotency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "idempotency_key",
            nullable = false,
            unique = true
    )
    private String idempotencyKey;

    @Column(
            name = "review_id",
            nullable = false
    )
    private Long reviewId;

    public ReviewIdempotency() {
    }

    public ReviewIdempotency(
            String idempotencyKey,
            Long reviewId
    ) {
        this.idempotencyKey = idempotencyKey;
        this.reviewId = reviewId;
    }

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Long getReviewId() {
        return reviewId;
    }
}