package edu.platform.enrollment.service;

import jakarta.annotation.PostConstruct;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
public class PaidEnrollmentSagaTimeoutScheduler {

    private final DatabaseClient databaseClient;
    private final PaidEnrollmentSagaService sagaService;

    public PaidEnrollmentSagaTimeoutScheduler(
            DatabaseClient databaseClient,
            PaidEnrollmentSagaService sagaService) {

        this.databaseClient = databaseClient;
        this.sagaService = sagaService;
    }

    /**
     * Recovery после перезапуска координатора.
     *
     * Состояние Saga хранится в БД, поэтому после старта enrollment
     * необходимо снова проверить сохранённые незавершённые DEBITING Saga.
     *
     * Если timeout уже истёк во время остановки координатора,
     * компенсация запускается сразу.
     * Если timeout ещё не истёк, Saga остаётся DEBITING и
     * будет обработана обычным @Scheduled checkTimeouts().
     */
    @PostConstruct
    public void recoverAfterRestart() {

        databaseClient.sql("""
                SELECT id
                FROM paid_enrollment_sagas
                WHERE state = 'DEBITING'
                """)
                .map((row, metadata) ->
                        row.get("id", UUID.class))
                .all()
                .flatMap(this::recoverSaga)
                .onErrorResume(error -> Flux.empty())
                .then()
                .block();
    }

    private Mono<Void> recoverSaga(UUID sagaId) {

        return databaseClient.sql("""
                SELECT updated_at
                FROM paid_enrollment_sagas
                WHERE id = :sagaId
                  AND state = 'DEBITING'
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) ->
                        row.get("updated_at", java.time.OffsetDateTime.class))
                .one()
                .flatMap(updatedAt -> {

                    java.time.OffsetDateTime timeoutAt =
                            updatedAt.plusSeconds(3);

                    if (java.time.OffsetDateTime.now().isBefore(timeoutAt)) {
                        return Mono.empty();
                    }

                    return startCompensation(sagaId);
                });
    }

    @Scheduled(fixedDelay = 1000)
    public void checkTimeouts() {

        databaseClient.sql("""
                SELECT id
                FROM paid_enrollment_sagas
                WHERE state = 'DEBITING'
                  AND updated_at < CURRENT_TIMESTAMP - INTERVAL '3 seconds'
                """)
                .map((row, metadata) ->
                        row.get("id", UUID.class))
                .all()
                .flatMap(this::startCompensation)
                .onErrorResume(error -> Flux.empty())
                .then()
                .block();

        databaseClient.sql("""
                SELECT id
                FROM paid_enrollment_sagas
                WHERE state = 'COMPENSATING'
                  AND refund_status = 'REQUIRED'
                  AND compensation_attempts < :maxAttempts
                """)
                .bind("maxAttempts", sagaService.getMaxCompensationAttempts())
                .map((row, metadata) ->
                        row.get("id", UUID.class))
                .all()
                .flatMap(this::retryCompensation)
                .onErrorResume(error -> Flux.empty())
                .then()
                .block();
    }

    private Mono<Void> startCompensation(UUID sagaId) {

        return databaseClient.sql("""
                UPDATE paid_enrollment_sagas
                SET state = 'COMPENSATING',
                    refund_status = 'REQUIRED',
                    seat_release_status = 'REQUIRED',
                    compensation_attempts = 0,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = :sagaId
                  AND state = 'DEBITING'
                """)
                .bind("sagaId", sagaId)
                .fetch()
                .rowsUpdated()
                .filter(rows -> rows > 0)
                .flatMap(rows ->
                        databaseClient.sql("""
                                INSERT INTO paid_enrollment_transitions (
                                    saga_id,
                                    from_state,
                                    to_state,
                                    reason
                                )
                                VALUES (
                                    :sagaId,
                                    'DEBITING',
                                    'COMPENSATING',
                                    'Payment timeout'
                                )
                                """)
                                .bind("sagaId", sagaId)
                                .fetch()
                                .rowsUpdated()
                                .then(sagaService.insertReleaseForTimeout(sagaId))
                )
                .then();
    }

    private Mono<Void> retryCompensation(UUID sagaId) {

        if (!sagaService.isRefundEnabled()) {

            return sagaService.incrementCompensationAttemptPublic(sagaId)
                    .then(
                            sagaService.getCompensationAttempts(sagaId)
                                    .flatMap(attempts -> {

                                        if (attempts >= sagaService.getMaxCompensationAttempts()) {
                                            return sagaService.moveToManualReview(
                                                    sagaId,
                                                    "Refund disabled, retry limit reached: "
                                                            + attempts
                                            );
                                        }

                                        return Mono.empty();
                                    })
                    );
        }

        return Mono.empty();
    }
}