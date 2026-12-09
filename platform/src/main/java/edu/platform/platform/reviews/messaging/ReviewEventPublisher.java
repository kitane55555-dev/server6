package edu.platform.platform.reviews.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.platform.platform.reviews.Review;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ReviewEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public ReviewEventPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(Review review) {

        UUID eventId = UUID.randomUUID();

        ReviewCreatedEvent event = new ReviewCreatedEvent(
                eventId,
                review.getId(),
                review.getCourseId(),
                review.getUserId(),
                review.getRating(),
                review.getBody()
        );

        try {
            String json = objectMapper.writeValueAsString(event);

            rabbitTemplate.convertAndSend(
                    ReviewRabbitConfig.EXCHANGE,
                    ReviewRabbitConfig.ROUTING_KEY,
                    json,
                    message -> {
                        message.getMessageProperties()
                                .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        return message;
                    }
            );

            System.out.println(
                    "REVIEW EVENT PUBLISHED: eventId=" + eventId
                            + ", reviewId=" + review.getId()
                            + ", courseId=" + review.getCourseId()
                            + ", rating=" + review.getRating()
            );

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize review event", e
            );
        }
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