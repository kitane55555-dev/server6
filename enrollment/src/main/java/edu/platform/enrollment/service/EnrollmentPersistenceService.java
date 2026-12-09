package edu.platform.enrollment.service;

import edu.platform.enrollment.dto.EnrollmentCreatedEvent;
import edu.platform.enrollment.dto.EnrollmentResponse;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
public class EnrollmentPersistenceService {

    private final DatabaseClient databaseClient;

    public EnrollmentPersistenceService(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @Transactional
    public Mono<EnrollmentResponse> create(
            Long courseId,
            Long userId,
            String idempotencyKey) {

        return databaseClient.sql("""
                INSERT INTO enrollments (course_id, user_id, idempotency_key)
                VALUES (:courseId, :userId, :idempotencyKey)
                ON CONFLICT (idempotency_key) DO NOTHING
                RETURNING id, course_id, user_id, event_id
                """)
                .bind("courseId", courseId)
                .bind("userId", userId)
                .bind("idempotencyKey", idempotencyKey)
                .map((row, metadata) -> new EnrollmentResponse(
                        row.get("id", Long.class),
                        row.get("course_id", Long.class),
                        row.get("user_id", Long.class),
                        row.get("event_id", UUID.class)
                ))
                .one()
                .flatMap(enrollment ->
                        saveOutboxEvent(enrollment)
                                .thenReturn(enrollment)
                )
                .switchIfEmpty(findByKey(idempotencyKey)
                        .flatMap(existing -> {
                            if (existing.courseId().equals(courseId)
                                    && existing.userId().equals(userId)) {
                                return Mono.just(existing);
                            }

                            return Mono.error(new ResponseStatusException(
                                    HttpStatus.CONFLICT,
                                    "Idempotency-Key was already used with different request data"
                            ));
                        }));
    }

    private Mono<Void> saveOutboxEvent(EnrollmentResponse enrollment) {

        EnrollmentCreatedEvent event = new EnrollmentCreatedEvent(
                enrollment.eventId(),
                enrollment.id(),
                enrollment.courseId(),
                enrollment.userId()
        );

        String payload = "{"
                + "\"eventId\":\"" + event.eventId() + "\","
                + "\"enrollmentId\":" + event.enrollmentId() + ","
                + "\"courseId\":" + event.courseId() + ","
                + "\"userId\":" + event.userId()
                + "}";

        return databaseClient.sql("""
                INSERT INTO outbox (
                    event_id,
                    aggregate_type,
                    aggregate_id,
                    event_type,
                    payload
                )
                VALUES (
                    :eventId,
                    'Enrollment',
                    :aggregateId,
                    'EnrollmentCreated',
                    :payload
                )
                """)
                .bind("eventId", enrollment.eventId())
                .bind("aggregateId", enrollment.id())
                .bind("payload", payload)
                .then();
    }

    private Mono<EnrollmentResponse> findByKey(String idempotencyKey) {
        return databaseClient.sql("""
                SELECT id, course_id, user_id, event_id
                FROM enrollments
                WHERE idempotency_key = :idempotencyKey
                """)
                .bind("idempotencyKey", idempotencyKey)
                .map((row, metadata) -> new EnrollmentResponse(
                        row.get("id", Long.class),
                        row.get("course_id", Long.class),
                        row.get("user_id", Long.class),
                        row.get("event_id", UUID.class)
                ))
                .one();
    }
}