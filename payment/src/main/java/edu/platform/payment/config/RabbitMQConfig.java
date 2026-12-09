package edu.platform.payment.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "enrollment.events";

    public static final String PAYMENT_COMMAND_QUEUE =
            "payment.command.queue";

    public static final String PAYMENT_COMMAND_ROUTING_KEY =
            "payment.debit";

    public static final String PAYMENT_RESPONSE_ROUTING_KEY =
            "payment.response";

    @Bean
    public DirectExchange enrollmentExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue paymentCommandQueue() {
        return QueueBuilder
                .durable(PAYMENT_COMMAND_QUEUE)
                .build();
    }

    @Bean
    public Binding paymentCommandBinding(
            Queue paymentCommandQueue,
            DirectExchange enrollmentExchange) {

        return BindingBuilder
                .bind(paymentCommandQueue)
                .to(enrollmentExchange)
                .with(PAYMENT_COMMAND_ROUTING_KEY);
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {

        SimpleRabbitListenerContainerFactory factory =
                new SimpleRabbitListenerContainerFactory();

        factory.setConnectionFactory(connectionFactory);
        factory.setAutoStartup(true);
        factory.setConcurrentConsumers(1);
        factory.setMaxConcurrentConsumers(1);

        return factory;
    }
}