package edu.platform.enrollment.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "enrollment.events";

    public static final String QUEUE = "enrollment.created.queue";
    public static final String ROUTING_KEY = "enrollment.created";

    public static final String SAGA_RESPONSE_QUEUE =
            "enrollment.saga.response.queue";

    public static final String CATALOG_RESERVE_RESPONSE_ROUTING_KEY =
            "catalog.reserve-seat.response";

    public static final String PAYMENT_RESPONSE_ROUTING_KEY =
            "payment.response";

    @Bean
    public DirectExchange enrollmentExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue enrollmentCreatedQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Binding enrollmentCreatedBinding(
            Queue enrollmentCreatedQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(enrollmentCreatedQueue)
                .to(enrollmentExchange)
                .with(ROUTING_KEY);
    }

    @Bean
    public Queue sagaResponseQueue() {
        return QueueBuilder
                .durable(SAGA_RESPONSE_QUEUE)
                .build();
    }

    @Bean
    public Binding catalogReserveResponseBinding(
            Queue sagaResponseQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(sagaResponseQueue)
                .to(enrollmentExchange)
                .with(CATALOG_RESERVE_RESPONSE_ROUTING_KEY);
    }

    @Bean
    public Binding paymentResponseBinding(
            Queue sagaResponseQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(sagaResponseQueue)
                .to(enrollmentExchange)
                .with(PAYMENT_RESPONSE_ROUTING_KEY);
    }

    @Bean
    public Binding catalogReleaseResponseBinding(
            Queue sagaResponseQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(sagaResponseQueue)
                .to(enrollmentExchange)
                .with("catalog.release-seat.response");
    }
}
