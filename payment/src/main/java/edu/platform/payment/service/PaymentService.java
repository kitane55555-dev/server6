package edu.platform.payment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.payment.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

@Service
public class PaymentService {

    private final DatabaseClient databaseClient;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public PaymentService(
            DatabaseClient databaseClient,
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper) {

        this.databaseClient = databaseClient;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public Mono<Void> process(String payload) {
        return Mono.fromCallable(() -> objectMapper.readTree(payload))
                .flatMap(this::processCommand);
    }

    private Mono<Void> processCommand(JsonNode command) {

        UUID commandId = UUID.fromString(
                command.get("commandId").asText()
        );

        UUID sagaId = UUID.fromString(
                command.get("sagaId").asText()
        );

        Long enrollmentId =
                command.get("enrollmentId").asLong();

        BigDecimal amount =
                new BigDecimal(command.get("amount").asText());

        String mode =
                command.has("mode")
                        ? command.get("mode").asText()
                        : "success";

        return insertCommandIfNew(
                commandId,
                sagaId,
                enrollmentId,
                amount,
                mode
        )
        .flatMap(inserted -> {
            if (!inserted) {
                return Mono.empty();
            }

            return executePayment(
                    commandId,
                    sagaId,
                    enrollmentId,
                    amount,
                    mode
            );
        });
    }

    private Mono<Boolean> insertCommandIfNew(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            BigDecimal amount,
            String mode) {

        return databaseClient.sql("""
                INSERT INTO payment_commands (
                    command_id,
                    saga_id,
                    enrollment_id,
                    amount,
                    mode
                )
                VALUES (
                    :commandId,
                    :sagaId,
                    :enrollmentId,
                    :amount,
                    :mode
                )
                ON CONFLICT (command_id) DO NOTHING
                RETURNING command_id
                """)
                .bind("commandId", commandId)
                .bind("sagaId", sagaId)
                .bind("enrollmentId", enrollmentId)
                .bind("amount", amount)
                .bind("mode", mode)
                .map((row, metadata) -> true)
                .one()
                .defaultIfEmpty(false);
    }

    private Mono<Void> executePayment(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            BigDecimal amount,
            String mode) {

        if ("delayed".equalsIgnoreCase(mode)) {
            return Mono.delay(Duration.ofSeconds(5))
                    .then(
                            publishResponse(
                                    commandId,
                                    sagaId,
                                    enrollmentId,
                                    amount,
                                    true,
                                    "Payment completed after delay"
                            )
                    );
        }

        boolean success =
                !"rejected".equalsIgnoreCase(mode);

        return publishResponse(
                commandId,
                sagaId,
                enrollmentId,
                amount,
                success,
                success
                        ? "Payment completed"
                        : "Payment rejected"
        );
    }

    private Mono<Void> publishResponse(
            UUID commandId,
            UUID sagaId,
            Long enrollmentId,
            BigDecimal amount,
            boolean success,
            String message) {

        UUID responseId = UUID.randomUUID();

        String payload = "{"
                + "\"responseId\":\"" + responseId + "\","
                + "\"commandId\":\"" + commandId + "\","
                + "\"sagaId\":\"" + sagaId + "\","
                + "\"enrollmentId\":" + enrollmentId + ","
                + "\"amount\":\"" + amount + "\","
                + "\"success\":" + success + ","
                + "\"message\":\"" + message + "\""
                + "}";

        return Mono.fromRunnable(() ->
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.EXCHANGE,
                        RabbitMQConfig.PAYMENT_RESPONSE_ROUTING_KEY,
                        payload
                )
        ).then();
    }
}