package edu.platform.platform.reviews.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReviewRabbitConfig {

    public static final String EXCHANGE = "review.events";
    public static final String QUEUE = "review.created.queue";
    public static final String ROUTING_KEY = "review.created";

    @Bean
    public DirectExchange reviewExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue reviewQueue() {
        return new Queue(QUEUE, true);
    }

    @Bean
    public Binding reviewBinding(
            Queue reviewQueue,
            DirectExchange reviewExchange
    ) {
        return BindingBuilder
                .bind(reviewQueue)
                .to(reviewExchange)
                .with(ROUTING_KEY);
    }
}