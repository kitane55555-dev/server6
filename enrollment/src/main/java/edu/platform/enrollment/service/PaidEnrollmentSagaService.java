package edu.platform.enrollment.service;

import edu.platform.enrollment.dto.PaidEnrollmentRequest;
import edu.platform.enrollment.dto.PaidEnrollmentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class PaidEnrollmentSagaService {

    private final DatabaseClient databaseClient;
    private final WebClient paymentClient;

    @Value("${saga.refund.enabled:true}")
    private boolean refundEnabled;

    @Value("${saga.compensation.max-attempts:3}")
    private int maxCompensationAttempts;

    public PaidEnrollmentSagaService(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
        this.paymentClient = WebClient.create("http://payment:8084");
    }

    @Transactional
    public Mono<PaidEnrollmentResponse> start(
            PaidEnrollmentRequest request,
            String idempotencyKey) {

        UUID sagaId = UUID.randomUUID();

        return databaseClient.sql("""
                INSERT INTO enrollments (
                    course_id,
                    user_id,
                    idempotency_key
                )
                VALUES (
                    :courseId,
                    :userId,
                    :idempotencyKey
                )
                ON CONFLICT (idempotency_key) DO NOTHING
                RETURNING id
                """)
                .bind("courseId", request.courseId())
                .bind("userId", request.userId())
                .bind("idempotencyKey", idempotencyKey)
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .flatMap(enrollmentId ->
                        createSaga(
                                sagaId,
                                enrollmentId,
                                request,
                                idempotencyKey
                        )
                )
                .switchIfEmpty(findByIdempotencyKey(idempotencyKey));
    }

    private Mono<PaidEnrollmentResponse> createSaga(
            UUID sagaId,
            Long enrollmentId,
            PaidEnrollmentRequest request,
            String idempotencyKey) {

        String mode = request.mode() == null || request.mode().isBlank()
                ? "success"
                : request.mode();

        return databaseClient.sql("""
                INSERT INTO paid_enrollment_sagas (
                    id,
                    enrollment_id,
                    course_id,
                    user_id,
                    amount,
                    state,
                    payment_mode,
                    refund_status,
                    seat_release_status,
                    idempotency_key
                )
                VALUES (
                    :id,
                    :enrollmentId,
                    :courseId,
                    :userId,
                    :amount,
                    'NEW',
                    :paymentMode,
                    'NOT_REQUIRED',
                    'NOT_REQUIRED',
                    :idempotencyKey
                )
                """)
                .bind("id", sagaId)
                .bind("enrollmentId", enrollmentId)
                .bind("courseId", request.courseId())
                .bind("userId", request.userId())
                .bind("amount", request.amount())
                .bind("paymentMode", mode)
                .bind("idempotencyKey", idempotencyKey)
                .fetch()
                .rowsUpdated()
                .then(insertTransition(
                        sagaId,
                        null,
                        "NEW",
                        "Saga created"
                ))
                .then(updateState(sagaId, "RESERVING"))
                .then(insertTransition(
                        sagaId,
                        "NEW",
                        "RESERVING",
                        "Start seat reservation"
                ))
                .then(insertReserveCommand(
                        sagaId,
                        enrollmentId,
                        request
                ))
                .thenReturn(
                        new PaidEnrollmentResponse(
                                sagaId,
                                enrollmentId,
                                request.courseId(),
                                request.userId(),
                                request.amount(),
                                "RESERVING"
                        )
                );
    }

    public Mono<PaidEnrollmentResponse> findByIdempotencyKey(
            String idempotencyKey) {

        return databaseClient.sql("""
                SELECT
                    id,
                    enrollment_id,
                    course_id,
                    user_id,
                    amount,
                    state
                FROM paid_enrollment_sagas
                WHERE idempotency_key = :idempotencyKey
                """)
                .bind("idempotencyKey", idempotencyKey)
                .map((row, metadata) ->
                        new PaidEnrollmentResponse(
                                row.get("id", UUID.class),
                                row.get("enrollment_id", Long.class),
                                row.get("course_id", Long.class),
                                row.get("user_id", Long.class),
                                row.get("amount", BigDecimal.class),
                                row.get("state", String.class)
                        ))
                .one();
    }

    public Mono<Void> handleCatalogReserveResponse(
            UUID commandId,
            UUID sagaId,
            boolean success,
            String message) {

        return registerMessage(
                commandId,
                sagaId,
                "catalog.reserve-seat.response"
        )
        .flatMap(firstTime -> {

            if (!firstTime) {
                return Mono.empty();
            }

            if (!success) {
                return updateState(sagaId, "COMPENSATING")
                        .then(markSeatReleaseRequired(sagaId))
                        .then(insertTransition(
                                sagaId,
                                "RESERVING",
                                "COMPENSATING",
                                "Seat reservation rejected: " + message
                        ))
                        .then(insertReleaseCommand(sagaId));
            }

            return updateState(sagaId, "DEBITING")
                    .then(insertTransition(
                            sagaId,
                            "RESERVING",
                            "DEBITING",
                            "Seat reserved, start payment"
                    ))
                    .then(insertPaymentCommand(sagaId));
        });
    }

    public Mono<Void> handlePaymentResponse(
            UUID commandId,
            UUID sagaId,
            boolean success,
            String message) {

        return registerMessage(
                commandId,
                sagaId,
                "payment.response"
        )
        .flatMap(firstTime -> {

            if (!firstTime) {
                return Mono.empty();
            }

            if (success) {
                return getState(sagaId)
                        .flatMap(state -> {

                            if ("COMPENSATING".equals(state)) {
                                if (!refundEnabled) {
                                    return markRefundRequired(sagaId)
                                            .then(incrementCompensationAttempt(sagaId))
                                            .then(insertTransition(
                                                    sagaId,
                                                    "COMPENSATING",
                                                    "COMPENSATING",
                                                    "Late payment success, refund disabled"
                                            ));
                                }

                                return markRefundRequired(sagaId)
                                        .then(refundPayment(sagaId))
                                        .then(insertTransition(
                                                sagaId,
                                                "COMPENSATING",
                                                "COMPENSATING",
                                                "Late payment success, refund completed"
                                        ));
                            }

                            return updateState(sagaId, "CONFIRMED")
                                    .then(insertTransition(
                                            sagaId,
                                            "DEBITING",
                                            "CONFIRMED",
                                            "Payment completed"
                                    ))
                                    .then(publishEnrollmentConfirmed(sagaId));
                        });
            }

            return updateState(sagaId, "COMPENSATING")
                    .then(markSeatReleaseRequired(sagaId))
                    .then(insertTransition(
                            sagaId,
                            "DEBITING",
                            "COMPENSATING",
                            "Payment rejected: " + message
                    ))
                    .then(insertReleaseCommand(sagaId));
        });
    }

    public Mono<Void> handleCatalogReleaseResponse(
            UUID commandId,
            UUID sagaId,
            boolean success,
            String message) {

        return registerMessage(
                commandId,
                sagaId,
                "catalog.release-seat.response"
        )
        .flatMap(firstTime -> {

            if (!firstTime) {
                return Mono.empty();
            }

            if (success) {
                return markSeatReleased(sagaId)
                        .then(checkCompensationComplete(
                                sagaId,
                                "Seat released: " + message
                        ));
            }

            return Mono.empty();
        });
    }

    public Mono<String> getState(UUID sagaId) {

        return databaseClient.sql("""
                SELECT state
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        row.get("state", String.class))
                .one();
    }

    private Mono<Void> updateState(
            UUID sagaId,
            String state) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET state = :state,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("state", state)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> insertTransition(
            UUID sagaId,
            String fromState,
            String toState,
            String reason) {

        DatabaseClient.GenericExecuteSpec query = databaseClient.sql("""
                INSERT INTO paid_enrollment_transitions (
                    saga_id,
                    from_state,
                    to_state,
                    reason
                )
                VALUES (
                    :sagaId,
                    :fromState,
                    :toState,
                    :reason
                )
                """)
                .bind("sagaId", sagaId)
                .bind("toState", toState)
                .bind("reason", reason);

        if (fromState == null) {
            query = query.bindNull("fromState", String.class);
        } else {
            query = query.bind("fromState", fromState);
        }

        return query
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Boolean> registerMessage(
            UUID messageId,
            UUID sagaId,
            String messageType) {

        return databaseClient.sql("""
                INSERT INTO paid_enrollment_messages (
                    message_id,
                    saga_id,
                    message_type
                )
                VALUES (
                    :messageId,
                    :sagaId,
                    :messageType
                )
                ON CONFLICT (message_id) DO NOTHING
                """)
                .bind("messageId", messageId)
                .bind("sagaId", sagaId)
                .bind("messageType", messageType)
                .fetch()
                .rowsUpdated()
                .map(rows -> rows == 1);
    }

    private Mono<Void> insertReserveCommand(
            UUID sagaId,
            Long enrollmentId,
            PaidEnrollmentRequest request) {

        UUID commandId = UUID.randomUUID();

        String payload = "{"
                + "\"commandId\":\"" + commandId + "\","
                + "\"sagaId\":\"" + sagaId + "\","
                + "\"enrollmentId\":" + enrollmentId + ","
                + "\"courseId\":" + request.courseId() + ","
                + "\"userId\":" + request.userId()
                + "}";

        return insertOutbox(
                commandId,
                enrollmentId,
                "ReserveSeatCommand",
                payload,
                "catalog.reserve-seat"
        );
    }

    private Mono<Void> insertPaymentCommand(UUID sagaId) {

        return databaseClient.sql("""
                SELECT
                    enrollment_id,
                    course_id,
                    user_id,
                    amount,
                    payment_mode
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        new SagaPaymentData(
                                row.get("enrollment_id", Long.class),
                                row.get("course_id", Long.class),
                                row.get("user_id", Long.class),
                                row.get("amount", BigDecimal.class),
                                row.get("payment_mode", String.class)
                        ))
                .one()
                .flatMap(data -> {

                    UUID commandId = UUID.randomUUID();

                    String payload = "{"
                            + "\"commandId\":\"" + commandId + "\","
                            + "\"sagaId\":\"" + sagaId + "\","
                            + "\"enrollmentId\":" + data.enrollmentId() + ","
                            + "\"courseId\":" + data.courseId() + ","
                            + "\"userId\":" + data.userId() + ","
                            + "\"amount\":\"" + data.amount() + "\","
                            + "\"mode\":\"" + data.mode() + "\""
                            + "}";

                    return insertOutbox(
                            commandId,
                            data.enrollmentId(),
                            "DebitPaymentCommand",
                            payload,
                            "payment.debit"
                    );
                });
    }

    private Mono<Void> markSeatReleaseRequired(UUID sagaId) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET seat_release_status = 'REQUIRED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> markSeatReleased(UUID sagaId) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET seat_release_status = 'CONFIRMED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> markRefundRequired(UUID sagaId) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET refund_status = 'REQUIRED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> markRefunded(UUID sagaId) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET refund_status = 'CONFIRMED',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private Mono<Void> checkCompensationComplete(
            UUID sagaId,
            String message) {

        return databaseClient.sql("""
                SELECT
                    refund_status,
                    seat_release_status
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        new CompensationState(
                                row.get("refund_status", String.class),
                                row.get("seat_release_status", String.class)
                        ))
                .one()
                .flatMap(state -> {

                    boolean refundDone =
                            "NOT_REQUIRED".equals(state.refundStatus())
                                    || "CONFIRMED".equals(state.refundStatus());

                    boolean seatDone =
                            "CONFIRMED".equals(state.seatReleaseStatus());

                    if (!refundDone || !seatDone) {
                        return Mono.empty();
                    }

                    return updateState(sagaId, "CANCELLED")
                            .then(insertTransition(
                                    sagaId,
                                    "COMPENSATING",
                                    "CANCELLED",
                                    "All compensations confirmed: " + message
                            ));
                });
    }

    private Mono<Void> refundPayment(UUID sagaId) {

        UUID refundCommandId = UUID.randomUUID();

        return paymentClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/payments/refund")
                        .queryParam("refundCommandId", refundCommandId)
                        .queryParam("sagaId", sagaId)
                        .build())
                .retrieve()
                .bodyToMono(String.class)
                .then(markRefunded(sagaId))
                .then(checkCompensationComplete(
                        sagaId,
                        "Payment refunded"
                ));
    }

    private Mono<Void> insertReleaseCommand(UUID sagaId) {

        return databaseClient.sql("""
                SELECT
                    enrollment_id,
                    course_id
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        new SagaReleaseData(
                                row.get("enrollment_id", Long.class),
                                row.get("course_id", Long.class)
                        ))
                .one()
                .flatMap(data -> {

                    UUID commandId = UUID.randomUUID();

                    String payload = "{"
                            + "\"commandId\":\"" + commandId + "\","
                            + "\"sagaId\":\"" + sagaId + "\","
                            + "\"enrollmentId\":" + data.enrollmentId() + ","
                            + "\"courseId\":" + data.courseId()
                            + "}";

                    return insertOutbox(
                            commandId,
                            data.enrollmentId(),
                            "ReleaseSeatCommand",
                            payload,
                            "catalog.release-seat"
                    );
                });
    }

    public Mono<Void> insertReleaseForTimeout(UUID sagaId) {
        return insertReleaseCommand(sagaId);
    }

    private Mono<Void> publishEnrollmentConfirmed(UUID sagaId) {

        return databaseClient.sql("""
                SELECT
                    enrollment_id,
                    course_id,
                    user_id
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        new SagaConfirmedData(
                                row.get("enrollment_id", Long.class),
                                row.get("course_id", Long.class),
                                row.get("user_id", Long.class)
                        ))
                .one()
                .flatMap(data -> {

                    UUID eventId = UUID.randomUUID();

                    String payload = "{"
                            + "\"eventId\":\"" + eventId + "\","
                            + "\"sagaId\":\"" + sagaId + "\","
                            + "\"enrollmentId\":" + data.enrollmentId() + ","
                            + "\"courseId\":" + data.courseId() + ","
                            + "\"userId\":" + data.userId()
                            + "}";

                    return insertOutbox(
                            eventId,
                            data.enrollmentId(),
                            "EnrollmentConfirmed",
                            payload,
                            "enrollment.confirmed"
                    );
                });
    }

    private Mono<Void> insertOutbox(
            UUID eventId,
            Long aggregateId,
            String eventType,
            String payload,
            String routingKey) {

        return databaseClient.sql("""
                INSERT INTO outbox (
                    event_id,
                    aggregate_type,
                    aggregate_id,
                    event_type,
                    payload,
                    routing_key
                )
                VALUES (
                    :eventId,
                    'PaidEnrollmentSaga',
                    :aggregateId,
                    :eventType,
                    :payload,
                    :routingKey
                )
                ON CONFLICT (event_id) DO NOTHING
                """)
                .bind("eventId", eventId)
                .bind("aggregateId", aggregateId)
                .bind("eventType", eventType)
                .bind("payload", payload)
                .bind("routingKey", routingKey)
                .fetch()
                .rowsUpdated()
                .then();
    }

    private record SagaPaymentData(
            Long enrollmentId,
            Long courseId,
            Long userId,
            BigDecimal amount,
            String mode
    ) {
    }

    private record SagaReleaseData(
            Long enrollmentId,
            Long courseId
    ) {
    }

    private record SagaConfirmedData(
            Long enrollmentId,
            Long courseId,
            Long userId
    ) {
    }

    private record CompensationState(
            String refundStatus,
            String seatReleaseStatus
    ) {
    }

    private Mono<Void> incrementCompensationAttempt(UUID sagaId) {
        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET compensation_attempts = compensation_attempts + 1,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .then();
    }

    public Mono<Integer> getCompensationAttempts(UUID sagaId) {
        return databaseClient.sql("""
                SELECT compensation_attempts
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        row.get("compensation_attempts", Integer.class))
                .one();
    }

    public int getMaxCompensationAttempts() {
        return maxCompensationAttempts;
    }

    public boolean isRefundEnabled() {
        return refundEnabled;
    }

    public Mono<Void> incrementCompensationAttemptPublic(UUID sagaId) {
        return incrementCompensationAttempt(sagaId);
    }

    public Mono<Void> moveToManualReview(
            UUID sagaId,
            String reason) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET state = 'MANUAL_REVIEW',
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                  AND state = 'COMPENSATING'
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .filter(rows -> rows > 0)
                .flatMap(rows ->
                        insertTransition(
                                sagaId,
                                "COMPENSATING",
                                "MANUAL_REVIEW",
                                reason
                        ))
                .then();
    }

    public Mono<Void> markCompensationAttempt(
            UUID sagaId,
            String reason) {

        return incrementCompensationAttempt(sagaId)
                .then(getCompensationAttempts(sagaId))
                .flatMap(attempts -> {

                    if (attempts >= maxCompensationAttempts) {
                        return moveToManualReview(
                                sagaId,
                                reason + " Attempts: " + attempts
                        );
                    }

                    return insertTransition(
                            sagaId,
                            "COMPENSATING",
                            "COMPENSATING",
                            reason + " Attempt: " + attempts
                    );
                });
    }
}