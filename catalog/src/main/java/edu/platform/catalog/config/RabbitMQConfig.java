package edu.platform.catalog.config;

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

    public static final String RESERVE_QUEUE =
            "catalog.reserve-seat.queue";

    public static final String RELEASE_QUEUE =
            "catalog.release-seat.queue";

    public static final String RESERVE_ROUTING_KEY =
            "catalog.reserve-seat";

    public static final String RELEASE_ROUTING_KEY =
            "catalog.release-seat";

    public static final String RESERVE_RESPONSE_ROUTING_KEY =
            "catalog.reserve-seat.response";

    public static final String RELEASE_RESPONSE_ROUTING_KEY =
            "catalog.release-seat.response";

    @Bean
    public DirectExchange enrollmentExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue reserveSeatQueue() {
        return QueueBuilder.durable(RESERVE_QUEUE).build();
    }

    @Bean
    public Binding reserveSeatBinding(
            Queue reserveSeatQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(reserveSeatQueue)
                .to(enrollmentExchange)
                .with(RESERVE_ROUTING_KEY);
    }

    @Bean
    public Queue releaseSeatQueue() {
        return QueueBuilder.durable(RELEASE_QUEUE).build();
    }

    @Bean
    public Binding releaseSeatBinding(
            Queue releaseSeatQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(releaseSeatQueue)
                .to(enrollmentExchange)
                .with(RELEASE_ROUTING_KEY);
    }
}
