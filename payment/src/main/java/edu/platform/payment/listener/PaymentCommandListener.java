package edu.platform.payment.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.payment.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class PaymentCommandListener {

    private final DatabaseClient databaseClient;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public PaymentCommandListener(
            DatabaseClient databaseClient,
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper) {

        this.databaseClient = databaseClient;
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.PAYMENT_COMMAND_QUEUE)
    public void receive(String payload) {

        System.out.println(
                "PAYMENT COMMAND RECEIVED: " + payload
        );

        try {
            JsonNode command = objectMapper.readTree(payload);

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

            process(
                    commandId,
                    sagaId,
                    enrollmentId,
                    amount,
                    mode
            ).block();

            System.out.println(
                    "PAYMENT COMMAND PROCESSED: commandId="
                            + commandId
                            + ", sagaId=" + sagaId
            );

        } catch (Exception exception) {

            System.err.println(
                    "PAYMENT COMMAND ERROR: payload="
                            + payload
                            + ", error="
                            + exception
            );

            throw new IllegalStateException(
                    "Cannot process payment command",
                    exception
            );
        }
    }

    private Mono<Void> process(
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
                """)
                .bind("commandId", commandId)
                .bind("sagaId", sagaId)
                .bind("enrollmentId", enrollmentId)
                .bind("amount", amount)
                .bind("mode", mode)
                .fetch()
                .rowsUpdated()
                .flatMap(rows -> {

                    if (rows == 0) {
                        return Mono.empty();
                    }

                    if ("delayed".equalsIgnoreCase(mode)) {
                        return Mono.delay(java.time.Duration.ofSeconds(6))
                                .then(sendResponse(
                                        commandId,
                                        sagaId,
                                        true,
                                        "Payment completed after delay"
                                ));
                    }

                    if ("rejected".equalsIgnoreCase(mode)) {
                        return sendResponse(
                                commandId,
                                sagaId,
                                false,
                                "Payment rejected"
                        );
                    }

                    return sendResponse(
                            commandId,
                            sagaId,
                            true,
                            "Payment completed"
                    );
                });
    }

    private Mono<Void> sendResponse(
            UUID commandId,
            UUID sagaId,
            boolean success,
            String message) {

        UUID responseId = UUID.randomUUID();

        String payload = "{"
                + "\"responseId\":\"" + responseId + "\","
                + "\"commandId\":\"" + commandId + "\","
                + "\"sagaId\":\"" + sagaId + "\","
                + "\"success\":" + success + ","
                + "\"message\":\"" + message + "\","
                + "\"type\":\"payment.response\""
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