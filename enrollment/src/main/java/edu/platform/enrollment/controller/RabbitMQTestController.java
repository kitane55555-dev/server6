package edu.platform.enrollment.controller;

import edu.platform.enrollment.config.RabbitMQConfig;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class RabbitMQTestController {

    private final RabbitTemplate rabbitTemplate;

    public RabbitMQTestController(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostMapping("/api/rabbitmq/test-invalid-routing")
    public String testInvalidRouting() {

        String correlationId = "invalid-routing-" + UUID.randomUUID();

        CorrelationData correlationData =
                new CorrelationData(correlationId);

        MessagePostProcessor persistent = message -> {
            message.getMessageProperties()
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties()
                    .setContentType("application/json");
            return message;
        };

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE,
                "enrollment.created.invalid",
                "{\"test\":\"invalid routing key\"}",
                persistent,
                correlationData
        );

        System.out.println(
                "INVALID ROUTING TEST SENT: " + correlationId
        );

        return "Test message sent with invalid routing key. Check RabbitMQ RETURN logs.";
    }
}