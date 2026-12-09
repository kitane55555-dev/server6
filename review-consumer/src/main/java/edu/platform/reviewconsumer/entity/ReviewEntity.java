package edu.platform.reviewconsumer.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "received_reviews")
public class ReviewEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "review_id", nullable = false)
    private Long reviewId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Integer rating;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    public ReviewEntity() {
    }

    public ReviewEntity(
            Long reviewId,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {
        this.reviewId = reviewId;
        this.courseId = courseId;
        this.userId = userId;
        this.rating = rating;
        this.body = body;
        this.receivedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getReviewId() { return reviewId; }
    public Long getCourseId() { return courseId; }
    public Long getUserId() { return userId; }
    public Integer getRating() { return rating; }
    public String getBody() { return body; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
}