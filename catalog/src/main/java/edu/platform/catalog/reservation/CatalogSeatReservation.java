package edu.platform.catalog.reservation;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.util.UUID;

@Table("catalog_seat_reservations")
public class CatalogSeatReservation {

    @Id
    private Long id;

    private UUID reservationId;
    private UUID commandId;
    private UUID sagaId;
    private Long enrollmentId;
    private Long courseId;
    private Long userId;
    private String status;

    public CatalogSeatReservation() {
    }

    public Long getId() {
        return id;
    }

    public UUID getReservationId() {
        return reservationId;
    }

    public UUID getCommandId() {
        return commandId;
    }

    public UUID getSagaId() {
        return sagaId;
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

    public String getStatus() {
        return status;
    }
}
