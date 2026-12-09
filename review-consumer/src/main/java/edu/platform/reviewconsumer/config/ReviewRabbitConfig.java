package edu.platform.reviewconsumer.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReviewRabbitConfig {

    @Bean
    public DirectExchange reviewExchange() {
        return new DirectExchange(
                "review.events",
                true,
                false
        );
    }

    @Bean
    public Queue reviewQueue() {
        return new Queue(
                "review.created.queue",
                true
        );
    }

    @Bean
    public Binding reviewBinding(
            Queue reviewQueue,
            DirectExchange reviewExchange
    ) {
        return BindingBuilder
                .bind(reviewQueue)
                .to(reviewExchange)
                .with("review.created");
    }

    @Bean
    public Queue reviewHandler2Queue() {
        return new Queue(
                "review.created.handler2.queue",
                true
        );
    }

    @Bean
    public Binding reviewHandler2Binding(
            Queue reviewHandler2Queue,
            DirectExchange reviewExchange
    ) {
        return BindingBuilder
                .bind(reviewHandler2Queue)
                .to(reviewExchange)
                .with("review.created");
    }

    @Bean
    public DirectExchange reviewDeadLetterExchange() {
        return new DirectExchange(
                "review.dlx",
                true,
                false
        );
    }

    @Bean
    public Queue reviewDeadLetterQueue() {
        return new Queue(
                "review.created.dlq",
                true
        );
    }

    @Bean
    public Binding reviewDeadLetterBinding(
            Queue reviewDeadLetterQueue,
            DirectExchange reviewDeadLetterExchange
    ) {
        return BindingBuilder
                .bind(reviewDeadLetterQueue)
                .to(reviewDeadLetterExchange)
                .with("review.dead");
    }

    @Bean
    public DirectExchange enrollmentExchange() {
        return new DirectExchange(
                "enrollment.events",
                true,
                false
        );
    }

    @Bean
    public Queue enrollmentCreatedQueue() {
        return new Queue(
                "enrollment.created.queue",
                true
        );
    }

    @Bean
    public Binding enrollmentCreatedBinding(
            Queue enrollmentCreatedQueue,
            DirectExchange enrollmentExchange
    ) {
        return BindingBuilder
                .bind(enrollmentCreatedQueue)
                .to(enrollmentExchange)
                .with("enrollment.created");
    }
    @Bean
    public Queue enrollmentConfirmedQueue() {
        return new Queue(
                "enrollment.confirmed.queue",
                true
        );
    }

    @Bean
    public Binding enrollmentConfirmedBinding(
            Queue enrollmentConfirmedQueue,
            DirectExchange enrollmentExchange
    ) {
        return BindingBuilder
                .bind(enrollmentConfirmedQueue)
                .to(enrollmentExchange)
                .with("enrollment.confirmed");
    }
}