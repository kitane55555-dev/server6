package edu.platform.reviewconsumer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "review_invitations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_review_invitation_enrollment",
                        columnNames = "enrollment_id"
                )
        }
)
public class ReviewInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "enrollment_id", nullable = false, unique = true)
    private Long enrollmentId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public ReviewInvitation() {
    }

    public ReviewInvitation(
            String eventId,
            Long enrollmentId,
            Long courseId,
            Long userId
    ) {
        this.eventId = eventId;
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.userId = userId;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public Long getEnrollmentId() {
        return enrollmentId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}