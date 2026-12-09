package edu.platform.reviewconsumer.listener;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import edu.platform.reviewconsumer.service.ReviewInvitationService;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class EnrollmentCreatedInvitationListener {

    private final ReviewInvitationService invitationService;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;

    @Value("${review.consumer.test-delay-after-commit-ms:0}")
    private long testDelayAfterCommitMs;

    @Autowired
    public EnrollmentCreatedInvitationListener(
            ReviewInvitationService invitationService,
            ObjectMapper objectMapper,
            RabbitTemplate rabbitTemplate
    ) {
        this.invitationService = invitationService;
        this.objectMapper = objectMapper;
        this.rabbitTemplate = rabbitTemplate;
    }

    @RabbitListener(queues = "enrollment.confirmed.queue")
    public void receive(
            Message message,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag
    ) throws IOException {

        String json = new String(
                message.getBody(),
                StandardCharsets.UTF_8
        );

        EnrollmentConfirmedEvent event;

        try {
            event = objectMapper.readValue(
                    json,
                    EnrollmentConfirmedEvent.class
            );
        } catch (JsonProcessingException e) {

            sendToDlq(message, "INVALID_JSON");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "ENROLLMENT CONFIRMED INVALID JSON SENT TO DLQ: "
                            + e.getMessage()
            );
            return;
        }

        if (event.eventId() == null
                || event.enrollmentId() == null
                || event.courseId() == null
                || event.userId() == null) {

            sendToDlq(message, "INVALID_DATA");
            channel.basicAck(deliveryTag, false);

            System.err.println(
                    "ENROLLMENT CONFIRMED INVALID DATA SENT TO DLQ: eventId="
                            + event.eventId()
            );
            return;
        }

        try {

            System.out.println(
                    "ENROLLMENT CONFIRMED RECEIVED: eventId="
                            + event.eventId()
                            + ", sagaId="
                            + event.sagaId()
                            + ", enrollmentId="
                            + event.enrollmentId()
                            + ", courseId="
                            + event.courseId()
                            + ", userId="
                            + event.userId()
            );

            boolean created =
                    invitationService.process(
                            event.eventId().toString(),
                            event.enrollmentId(),
                            event.courseId(),
                            event.userId()
                    );

            if (created) {
                System.out.println(
                        "REVIEW INVITATION CREATED AFTER CONFIRMED: "
                                + "eventId=" + event.eventId()
                                + ", enrollmentId="
                                + event.enrollmentId()
                );
            } else {
                System.out.println(
                        "REVIEW INVITATION SKIPPED AS DUPLICATE: "
                                + "eventId=" + event.eventId()
                                + ", enrollmentId="
                                + event.enrollmentId()
                );
            }

            if (testDelayAfterCommitMs > 0) {
                System.out.println(
                        "ENROLLMENT CONFIRMED CONSUMER TEST DELAY AFTER COMMIT: "
                                + testDelayAfterCommitMs
                                + " ms, eventId="
                                + event.eventId()
                );

                Thread.sleep(testDelayAfterCommitMs);
            }

            channel.basicAck(deliveryTag, false);

            System.out.println(
                    "ENROLLMENT CONFIRMED CONSUMER ACK SENT: eventId="
                            + event.eventId()
                            + ", enrollmentId="
                            + event.enrollmentId()
            );

        } catch (Exception e) {

            System.err.println(
                    "ENROLLMENT CONFIRMED INVITATION PROCESSING FAILED: "
                            + "eventId=" + event.eventId()
                            + ", enrollmentId="
                            + event.enrollmentId()
                            + ", error=" + e.getMessage()
            );

            sendToDlq(
                    message,
                    "INVITATION_PROCESSING_FAILED"
            );

            channel.basicAck(deliveryTag, false);
        }
    }

    private void sendToDlq(
            Message message,
            String reason
    ) {

        message.getMessageProperties().setHeader(
                "x-enrollment-error",
                reason
        );

        rabbitTemplate.send(
                "review.dlx",
                "review.dead",
                message
        );
    }

    public record EnrollmentConfirmedEvent(
            UUID eventId,
            UUID sagaId,
            Long enrollmentId,
            Long courseId,
            Long userId
    ) {
    }
}