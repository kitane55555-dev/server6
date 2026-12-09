package edu.platform.reviewconsumer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "inbox",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_inbox_event_handler",
                        columnNames = {"event_id", "handler_id"}
                )
        }
)
public class InboxEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Column(name = "handler_id", nullable = false)
    private String handlerId;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;

    public InboxEntity() {
    }

    public InboxEntity(
            String eventId,
            String handlerId
    ) {
        this.eventId = eventId;
        this.handlerId = handlerId;
        this.processedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getHandlerId() {
        return handlerId;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
}