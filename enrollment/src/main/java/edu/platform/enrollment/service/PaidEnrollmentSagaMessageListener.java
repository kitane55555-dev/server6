package edu.platform.enrollment.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.enrollment.config.RabbitMQConfig;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PaidEnrollmentSagaMessageListener {

    private final PaidEnrollmentSagaService sagaService;
    private final ObjectMapper objectMapper;

    public PaidEnrollmentSagaMessageListener(
            PaidEnrollmentSagaService sagaService,
            ObjectMapper objectMapper) {

        this.sagaService = sagaService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(
            queues = RabbitMQConfig.SAGA_RESPONSE_QUEUE
    )
    public void receive(Message rabbitMessage) {

        String payload =
                new String(rabbitMessage.getBody());

        String routingKey =
                rabbitMessage
                        .getMessageProperties()
                        .getReceivedRoutingKey();

        System.out.println(
                "SAGA RESPONSE RECEIVED: routingKey="
                        + routingKey
                        + ", payload="
                        + payload
        );

        try {
            JsonNode message =
                    objectMapper.readTree(payload);

            JsonNode commandIdNode =
                    message.get("commandId");

            JsonNode sagaIdNode =
                    message.get("sagaId");

            if (commandIdNode == null || commandIdNode.isNull()) {
                throw new IllegalStateException(
                        "Saga response does not contain commandId: "
                                + payload
                );
            }

            if (sagaIdNode == null || sagaIdNode.isNull()) {
                throw new IllegalStateException(
                        "Saga response does not contain sagaId: "
                                + payload
                );
            }

            UUID commandId =
                    UUID.fromString(commandIdNode.asText());

            UUID sagaId =
                    UUID.fromString(sagaIdNode.asText());

            boolean success =
                    message.path("success").asBoolean(false);

            String text =
                    message.path("message").asText("");

            if (RabbitMQConfig.CATALOG_RESERVE_RESPONSE_ROUTING_KEY
                    .equals(routingKey)) {

                sagaService
                        .handleCatalogReserveResponse(
                                commandId,
                                sagaId,
                                success,
                                text
                        )
                        .block();

                System.out.println(
                        "SAGA RESERVE RESPONSE PROCESSED: sagaId="
                                + sagaId
                                + ", commandId="
                                + commandId
                                + ", success="
                                + success
                );

                return;
            }

            if ("catalog.release-seat.response"
                    .equals(routingKey)) {

                sagaService
                        .handleCatalogReleaseResponse(
                                commandId,
                                sagaId,
                                success,
                                text
                        )
                        .block();

                System.out.println(
                        "SAGA RELEASE RESPONSE PROCESSED: sagaId="
                                + sagaId
                                + ", commandId="
                                + commandId
                                + ", success="
                                + success
                );

                return;
            }

            if (RabbitMQConfig.PAYMENT_RESPONSE_ROUTING_KEY
                    .equals(routingKey)) {

                sagaService
                        .handlePaymentResponse(
                                commandId,
                                sagaId,
                                success,
                                text
                        )
                        .block();

                System.out.println(
                        "SAGA PAYMENT RESPONSE PROCESSED: sagaId="
                                + sagaId
                                + ", commandId="
                                + commandId
                                + ", success="
                                + success
                );

                return;
            }

            throw new IllegalStateException(
                    "Unknown Saga response routing key: "
                            + routingKey
            );

        } catch (Exception exception) {

            System.err.println(
                    "SAGA RESPONSE ERROR: routingKey="
                            + routingKey
                            + ", payload="
                            + payload
                            + ", error="
                            + exception
            );

            throw new IllegalStateException(
                    "Cannot process paid enrollment Saga response",
                    exception
            );
        }
    }
}