package edu.platform.reviewconsumer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "received_enrollment_events",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_received_event_id",
            columnNames = "event_id"
        )
    }
)
public class EnrollmentEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;

    @Column(name = "enrollment_id", nullable = false)
    private Long enrollmentId;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    public EnrollmentEventEntity() {
    }

    public EnrollmentEventEntity(
            String eventId,
            Long enrollmentId,
            Long courseId,
            Long userId
    ) {
        this.eventId = eventId;
        this.enrollmentId = enrollmentId;
        this.courseId = courseId;
        this.userId = userId;
        this.receivedAt = LocalDateTime.now();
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

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }
}