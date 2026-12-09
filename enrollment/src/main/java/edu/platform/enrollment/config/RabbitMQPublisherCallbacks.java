package edu.platform.enrollment.config;

import jakarta.annotation.PostConstruct;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMQPublisherCallbacks {

    private final RabbitTemplate rabbitTemplate;

    public RabbitMQPublisherCallbacks(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostConstruct
    public void configureCallbacks() {

        // Подтверждение или отказ брокера
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {

            String id = correlationData != null
                    ? correlationData.getId()
                    : "unknown";

            if (!ack) {
                System.err.println(
                        "PUBLISH NACK: id=" + id + ", cause=" + cause
                );
                return;
            }

            // ACK не означает, что сообщение попало в очередь
            if (correlationData != null
                    && correlationData.getReturned() != null) {

                System.err.println(
                        "PUBLISH NOT ROUTED: id=" + id
                );
                return;
            }

            System.out.println(
                    "PUBLISH ACK: id=" + id
            );
        });

        // Возврат сообщения, если подходящей очереди нет
        rabbitTemplate.setReturnsCallback(returned -> {

            System.err.println(
                    "PUBLISH RETURNED: exchange="
                            + returned.getExchange()
                            + ", routingKey="
                            + returned.getRoutingKey()
                            + ", replyCode="
                            + returned.getReplyCode()
                            + ", replyText="
                            + returned.getReplyText()
            );
        });
    }
}