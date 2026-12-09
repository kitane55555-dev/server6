package edu.platform.catalog.reservation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.catalog.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Service
public class CatalogSeatReservationService {

    private final DatabaseClient databaseClient;
    private final CatalogSeatReservationRepository reservationRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public CatalogSeatReservationService(
            DatabaseClient databaseClient,
            CatalogSeatReservationRepository reservationRepository,
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper) {

        this.databaseClient = databaseClient;
        this.reservationRepository = reservationRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public Mono<Void> reserve(String payload) {
        return Mono.fromCallable(() -> objectMapper.readTree(payload))
                .flatMap(this::reserveCommand);
    }

    public Mono<Void> release(String payload) {
        return Mono.fromCallable(() -> objectMapper.readTree(payload))
                .flatMap(this::releaseCommand);
    }

    private Mono<Void> reserveCommand(JsonNode command) {

        UUID commandId = UUID.fromString(
                command.get("commandId").asText()
        );

        UUID sagaId = UUID.fromString(
                command.get("sagaId").asText()
        );

        Long enrollmentId = command
                .get("enrollmentId")
                .asLong();

        Long courseId = command
                .get("courseId")
                .asLong();

        Long userId = command
                .get("userId")
                .asLong();

        return claimCommand(
                commandId,
                "ReserveSeatCommand"
        )
        .flatMap(firstTime -> {

            if (!firstTime) {
                return reservationRepository.findBySagaId(sagaId)
                        .flatMap(existing ->
                                publishReserveResponse(
                                        commandId,
                                        sagaId,
                                        enrollmentId,
                                        existing.getReservationId(),
                                        true,
                                        "Seat already reserved"
                                )
                        )
                        .switchIfEmpty(
                                Mono.empty()
                        );
            }

            return reservationRepository.findBySagaId(sagaId)
                    .flatMap(existing ->
                            publishReserveResponse(
                                    commandId,
                                    sagaId,
                                    enrollmentId,
                                    existing.getReservationId(),
                                    true,
                                    "Seat already reserved"
                            )
                    )
                    .switchIfEmpty(
                            createReservation(
                                    commandId,
                                    sagaId,
                                    enrollmentId,
                                    courseId,
                                    userId
                            )
                    );
        });
    }

    private Mono<Void> createReservation(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            Long courseId,
            Long userId) {

        UUID reservationId = UUID.randomUUID();

        return databaseClient.sql("""
                INSERT INTO catalog_seat_reservations (
                    reservation_id,
                    command_id,
                    saga_id,
                    enrollment_id,
                    course_id,
                    user_id,
                    status
                )
                VALUES (
                    :reservationId,
                    :commandId,
                    :sagaId,
                    :enrollmentId,
                    :courseId,
                    :userId,
                    'RESERVED'
                )
                """)
                .bind("reservationId", reservationId)
                .bind("commandId", commandId)
                .bind("sagaId", sagaId)
                .bind("enrollmentId", enrollmentId)
                .bind("courseId", courseId)
                .bind("userId", userId)
                .fetch()
                .rowsUpdated()
                .then(
                        publishReserveResponse(
                                commandId,
                                sagaId,
                                enrollmentId,
                                reservationId,
                                true,
                                "Seat reserved"
                        )
                );
    }

    private Mono<Void> releaseCommand(JsonNode command) {

        UUID commandId = UUID.fromString(
                command.get("commandId").asText()
        );

        UUID sagaId = UUID.fromString(
                command.get("sagaId").asText()
        );

        Long enrollmentId = command
                .get("enrollmentId")
                .asLong();

        return claimCommand(
                commandId,
                "ReleaseSeatCommand"
        )
        .flatMap(firstTime -> {

            if (!firstTime) {
                return publishReleaseResponse(
                        commandId,
                        sagaId,
                        enrollmentId,
                        true,
                        "Seat already released"
                );
            }

            return databaseClient.sql("""
                    UPDATE catalog_seat_reservations
                    SET status = 'RELEASED',
                        updated_at = CURRENT_TIMESTAMP
                    WHERE saga_id = :sagaId
                      AND status = 'RESERVED'
                    """)
                    .bind("sagaId", sagaId)
                    .fetch()
                    .rowsUpdated()
                    .flatMap(rows ->
                            publishReleaseResponse(
                                    commandId,
                                    sagaId,
                                    enrollmentId,
                                    true,
                                    rows > 0
                                            ? "Seat released"
                                            : "Seat already released"
                            )
                    );
        });
    }

    private Mono<Boolean> claimCommand(
            UUID commandId,
            String commandType) {

        return databaseClient.sql("""
                INSERT INTO catalog_processed_commands (
                    command_id,
                    command_type
                )
                VALUES (
                    :commandId,
                    :commandType
                )
                ON CONFLICT (command_id) DO NOTHING
                RETURNING command_id
                """)
                .bind("commandId", commandId)
                .bind("commandType", commandType)
                .map((row, metadata) -> true)
                .one()
                .defaultIfEmpty(false);
    }

    private Mono<Void> publishReserveResponse(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            UUID reservationId,
            boolean success,
            String message) {

        UUID responseId = UUID.randomUUID();

        String payload = "{"
                + "\"type\":\"catalog.reserve-seat.response\","
                + "\"responseId\":\"" + responseId + "\","
                + "\"commandId\":\"" + commandId + "\","
                + "\"sagaId\":\"" + sagaId + "\","
                + "\"enrollmentId\":" + enrollmentId + ","
                + "\"reservationId\":\"" + reservationId + "\","
                + "\"success\":" + success + ","
                + "\"message\":\"" + message + "\""
                + "}";

        return Mono.fromRunnable(() ->
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE,
                        RabbitMQConfig.RESERVE_RESPONSE_ROUTING_KEY,
                        payload
                )
        ).then();
    }

    private Mono<Void> publishReleaseResponse(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            boolean success,
            String message) {

        UUID responseId = UUID.randomUUID();

        String payload = "{"
                + "\"type\":\"catalog.release-seat.response\","
                + "\"responseId\":\"" + responseId + "\","
                + "\"commandId\":\"" + commandId + "\","
                + "\"sagaId\":\"" + sagaId + "\","
                + "\"enrollmentId\":" + enrollmentId + ","
                + "\"success\":" + success + ","
                + "\"message\":\"" + message + "\""
                + "}";

        return Mono.fromRunnable(() ->
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE,
                        RabbitMQConfig.RELEASE_RESPONSE_ROUTING_KEY,
                        payload
                )
        ).then();
    }
}