package edu.platform.reviewconsumer.listener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import edu.platform.reviewconsumer.service.ReviewInboxService;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class EnrollmentEventListener {

    private static final int MAX_ATTEMPTS = 3;

    private final ReviewInboxService reviewInboxService;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;

    @Value("${review-consumer.point9-delay-ms:0}")
    private long point9DelayMs;

    @Value("${review-consumer.point9-inbox-enabled:true}")
    private boolean point9InboxEnabled;

    public EnrollmentEventListener(
            ReviewInboxService reviewInboxService,
            ObjectMapper objectMapper,
            RabbitTemplate rabbitTemplate
    ) {
        this.reviewInboxService = reviewInboxService;
        this.objectMapper = objectMapper;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = "review.created.queue")
    public void receive(
            Message message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag
    ) throws IOException {

        String json = new String(
                message.getBody(),
                StandardCharsets.UTF_8
        );

        ReviewCreatedEvent event;

        try {
            event = objectMapper.readValue(
                    json,
                    ReviewCreatedEvent.class
            );
        } catch (JsonProcessingException e) {
            sendToDlq(message, "INVALID_JSON");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "INVALID MESSAGE SENT TO DLQ: " + e.getMessage()
            );
            return;
        }

        if (event.eventId() == null
                || event.reviewId() == null
                || event.courseId() == null
                || event.userId() == null
                || event.rating() == null
                || event.rating() < 1
                || event.rating() > 5
                || event.body() == null
                || event.body().isBlank()) {

            sendToDlq(message, "INVALID_DATA");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "INVALID DATA SENT TO DLQ: eventId="
                            + event.eventId()
                            + ", reviewId="
                            + event.reviewId()
            );
            return;
        }

        int attempt = getAttempt(message);

        try {
            System.out.println(
                    "REVIEW RECEIVED: eventId=" + event.eventId()
                            + ", reviewId=" + event.reviewId()
                            + ", attempt=" + attempt
            );

            Object testError = message.getMessageProperties()
                    .getHeaders()
                    .get("x-review-test-error");

            if (Boolean.TRUE.equals(testError)
                    || "true".equalsIgnoreCase(
                            String.valueOf(testError)
                    )) {

                throw new IllegalStateException(
                        "Simulated temporary error"
                );
            }

            boolean processed;

            if (point9InboxEnabled) {
                processed = reviewInboxService.process(
                        event.eventId().toString(),
                        event.reviewId(),
                        event.courseId(),
                        event.userId(),
                        event.rating(),
                        event.body()
                );
            } else {
                processed = reviewInboxService.processWithoutInbox(
                        event.reviewId(),
                        event.courseId(),
                        event.userId(),
                        event.rating(),
                        event.body()
                );
            }

            if (processed) {
                if (point9InboxEnabled) {
                    System.out.println(
                            "REVIEW COMMITTED WITH INBOX: eventId="
                                    + event.eventId()
                                    + ", reviewId=" + event.reviewId()
                    );
                } else {
                    System.out.println(
                            "REVIEW COMMITTED WITHOUT INBOX: eventId="
                                    + event.eventId()
                                    + ", reviewId=" + event.reviewId()
                    );
                }
            } else {
                System.out.println(
                        "REVIEW SKIPPED AS DUPLICATE: eventId="
                                + event.eventId()
                                + ", reviewId=" + event.reviewId()
                );
            }

            if (point9DelayMs > 0) {
                System.out.println(
                        "POINT 9 TEST DELAY: "
                                + point9DelayMs
                                + " ms"
                );
                Thread.sleep(point9DelayMs);
            }

            channel.basicAck(deliveryTag, false);

            System.out.println(
                    "REVIEW CONSUMER ACK SENT: eventId="
                            + event.eventId()
                            + ", reviewId="
                            + event.reviewId()
            );

        } catch (Exception e) {

            System.err.println(
                    "REVIEW PROCESSING FAILED: eventId="
                            + event.eventId()
                            + ", reviewId="
                            + event.reviewId()
                            + ", attempt=" + attempt
                            + ", error=" + e.getMessage()
            );

            if (attempt < MAX_ATTEMPTS) {

                message.getMessageProperties().setHeader(
                        "x-review-attempt",
                        attempt + 1
                );

                rabbitTemplate.send(
                        "review.events",
                        "review.created",
                        message
                );

                channel.basicAck(deliveryTag, false);

                System.out.println(
                        "REVIEW RETRY PUBLISHED: eventId="
                                + event.eventId()
                                + ", reviewId="
                                + event.reviewId()
                                + ", nextAttempt="
                                + (attempt + 1)
                );

            } else {

                sendToDlq(
                        message,
                        "MAX_ATTEMPTS_EXCEEDED"
                );

                channel.basicAck(deliveryTag, false);

                System.err.println(
                        "REVIEW SENT TO DLQ AFTER 3 ATTEMPTS: eventId="
                                + event.eventId()
                                + ", reviewId="
                                + event.reviewId()
                );
            }
        }
    }

    @RabbitListener(queues = "review.created.handler2.queue")
    public void receiveSecondHandler(
            Message message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag
    ) throws IOException {

        String json = new String(
                message.getBody(),
                StandardCharsets.UTF_8
        );

        ReviewCreatedEvent event;

        try {
            event = objectMapper.readValue(
                    json,
                    ReviewCreatedEvent.class
            );
        } catch (JsonProcessingException e) {
            sendToDlq(message, "INVALID_JSON");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "SECOND HANDLER INVALID JSON SENT TO DLQ: "
                            + e.getMessage()
            );
            return;
        }

        if (event.eventId() == null) {
            sendToDlq(message, "INVALID_DATA");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "SECOND HANDLER INVALID DATA SENT TO DLQ"
            );
            return;
        }

        try {
            System.out.println(
                    "SECOND HANDLER RECEIVED: eventId="
                            + event.eventId()
                            + ", reviewId=" + event.reviewId()
            );

            boolean processed =
                    reviewInboxService.processSecondHandler(
                            event.eventId().toString()
                    );

            if (processed) {
                System.out.println(
                        "SECOND HANDLER COMMITTED: eventId="
                                + event.eventId()
                );
            } else {
                System.out.println(
                        "SECOND HANDLER SKIPPED AS DUPLICATE: eventId="
                                + event.eventId()
                );
            }

            channel.basicAck(deliveryTag, false);

            System.out.println(
                    "SECOND HANDLER ACK SENT: eventId="
                            + event.eventId()
            );

        } catch (Exception e) {

            System.err.println(
                    "SECOND HANDLER FAILED: eventId="
                            + event.eventId()
                            + ", error=" + e.getMessage()
            );

            channel.basicAck(deliveryTag, false);
        }
    }

    private int getAttempt(Message message) {

        Object value = message.getMessageProperties()
                .getHeaders()
                .get("x-review-attempt");

        if (value instanceof Number number) {
            return number.intValue();
        }

        return 1;
    }

    private void sendToDlq(
            Message message,
            String reason
    ) {

        message.getMessageProperties().setHeader(
                "x-review-error",
                reason
        );

        rabbitTemplate.send(
                "review.dlx",
                "review.dead",
                message
        );
    }

    public record ReviewCreatedEvent(
            UUID eventId,
            Long reviewId,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {
    }
}