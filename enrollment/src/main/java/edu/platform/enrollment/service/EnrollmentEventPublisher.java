package edu.platform.enrollment.service;

import edu.platform.enrollment.config.RabbitMQConfig;
import edu.platform.enrollment.dto.EnrollmentCreatedEvent;
import edu.platform.enrollment.dto.EnrollmentResponse;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class EnrollmentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public EnrollmentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(EnrollmentResponse enrollment) {

        EnrollmentCreatedEvent event = new EnrollmentCreatedEvent(
                enrollment.eventId(),
                enrollment.id(),
                enrollment.courseId(),
                enrollment.userId()
        );

        String json = "{"
                + "\"eventId\":\"" + event.eventId() + "\","
                + "\"enrollmentId\":" + event.enrollmentId() + ","
                + "\"courseId\":" + event.courseId() + ","
                + "\"userId\":" + event.userId()
                + "}";

        // Отдельный ID для каждой попытки публикации
        String correlationId = event.eventId() + "-" + UUID.randomUUID();

        CorrelationData correlationData =
                new CorrelationData(correlationId);

        MessagePostProcessor persistentMessage = message -> {
            message.getMessageProperties()
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties()
                    .setContentType("application/json");
            return message;
        };

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                RabbitMQConfig.ROUTING_KEY,
                json,
                persistentMessage,
                correlationData
        );

        System.out.println(
                "ENROLLMENT EVENT SENT: eventId="
                        + event.eventId()
                        + ", correlationId=" + correlationId
        );
    }
}