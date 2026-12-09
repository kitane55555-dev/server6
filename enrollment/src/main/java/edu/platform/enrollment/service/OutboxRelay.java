package edu.platform.enrollment.service;

import edu.platform.enrollment.config.RabbitMQConfig;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@EnableScheduling
@ConditionalOnProperty(
        name = "outbox.relay.enabled",
        havingValue = "true"
)
public class OutboxRelay {

    private final DatabaseClient databaseClient;
    private final RabbitTemplate rabbitTemplate;

    private final String workerId = "relay-" + UUID.randomUUID();

    private static final int BATCH_SIZE = 1;
    private static final int LEASE_SECONDS = 30;

    @Value("${outbox.relay.test-delay-ms:0}")
    private long testDelayMs;

    @Value("${outbox.relay.test-delay-after-ack-ms:0}")
    private long testDelayAfterAckMs;

    public OutboxRelay(
            DatabaseClient databaseClient,
            RabbitTemplate rabbitTemplate) {

        this.databaseClient = databaseClient;
        this.rabbitTemplate = rabbitTemplate;

        System.out.println(
                "OUTBOX RELAY STARTED: workerId=" + workerId
        );
    }

    @Scheduled(fixedDelayString = "${outbox.relay.poll-interval-ms:1000}")
    public void processOutbox() {

        List<OutboxEvent> events;

        try {
            events = claimEvents();
        } catch (Exception e) {
            System.err.println(
                    "OUTBOX CLAIM ERROR: " + e.getMessage()
            );
            return;
        }

        for (OutboxEvent event : events) {
            processEvent(event);
        }
    }

    private List<OutboxEvent> claimEvents() {

        return databaseClient.sql("""
                WITH candidates AS (
                    SELECT id
                    FROM outbox
                    WHERE status = 'PENDING'
                      AND (
                          locked_until IS NULL
                          OR locked_until < CURRENT_TIMESTAMP
                      )
                    ORDER BY created_at, id
                    FOR UPDATE SKIP LOCKED
                    LIMIT :batchSize
                )
                UPDATE outbox AS o
                SET locked_by = :workerId,
                    locked_until = CURRENT_TIMESTAMP
                        + (:leaseSeconds * INTERVAL '1 second'),
                    claim_token = gen_random_uuid(),
                    attempts = attempts + 1
                FROM candidates
                WHERE o.id = candidates.id
                RETURNING
                    o.id,
                    o.event_id,
                    o.payload,
                    o.routing_key,
                    o.claim_token
                """)
                .bind("batchSize", BATCH_SIZE)
                .bind("workerId", workerId)
                .bind("leaseSeconds", LEASE_SECONDS)
                .map((row, metadata) -> new OutboxEvent(
                        row.get("id", Long.class),
                        row.get("event_id", UUID.class),
                        row.get("payload", String.class),
                        row.get("routing_key", String.class),
                        row.get("claim_token", UUID.class)
                ))
                .all()
                .collectList()
                .block();
    }

    private void processEvent(OutboxEvent event) {

        try {
            System.out.println(
                    "OUTBOX CLAIMED: workerId=" + workerId
                            + ", eventId=" + event.eventId()
                            + ", routingKey=" + event.routingKey()
                            + ", claimToken=" + event.claimToken()
            );

            if (testDelayMs > 0) {
                Thread.sleep(testDelayMs);
            }

            CorrelationData correlationData =
                    new CorrelationData(
                            event.eventId() + "-" + event.claimToken()
                    );

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    event.routingKey(),
                    event.payload(),
                    message -> {
                        message.getMessageProperties()
                                .setDeliveryMode(
                                        MessageDeliveryMode.PERSISTENT
                                );
                        message.getMessageProperties()
                                .setContentType("application/json");
                        return message;
                    },
                    correlationData
            );

            CorrelationData.Confirm confirm =
                    correlationData.getFuture().get(10, TimeUnit.SECONDS);

            if (!confirm.isAck()) {
                throw new IllegalStateException(
                        "RabbitMQ NACK: " + confirm.getReason()
                );
            }

            if (testDelayAfterAckMs > 0) {
                Thread.sleep(testDelayAfterAckMs);
            }

            markPublished(event);

            System.out.println(
                    "OUTBOX PUBLISHED: workerId=" + workerId
                            + ", eventId=" + event.eventId()
                            + ", routingKey=" + event.routingKey()
            );

        } catch (Exception e) {

            releaseEvent(event, e.getMessage());

            System.err.println(
                    "OUTBOX PUBLISH ERROR: workerId=" + workerId
                            + ", eventId=" + event.eventId()
                            + ", error=" + e.getMessage()
            );
        }
    }

    private void markPublished(OutboxEvent event) {

        databaseClient.sql("""
                UPDATE outbox
                SET status = 'PUBLISHED',
                    published_at = CURRENT_TIMESTAMP,
                    locked_by = NULL,
                    locked_until = NULL,
                    claim_token = NULL,
                    last_error = NULL
                WHERE id = :id
                  AND claim_token = :claimToken
                """)
                .bind("id", event.id())
                .bind("claimToken", event.claimToken())
                .fetch()
                .rowsUpdated()
                .block();
    }

    private void releaseEvent(
            OutboxEvent event,
            String error) {

        databaseClient.sql("""
                UPDATE outbox
                SET locked_by = NULL,
                    locked_until = NULL,
                    claim_token = NULL,
                    last_error = :error
                WHERE id = :id
                  AND claim_token = :claimToken
                """)
                .bind("id", event.id())
                .bind("claimToken", event.claimToken())
                .bind(
                        "error",
                        error == null ? "Unknown error" : error
                )
                .fetch()
                .rowsUpdated()
                .block();
    }

    private record OutboxEvent(
            Long id,
            UUID eventId,
            String payload,
            String routingKey,
            UUID claimToken
    ) {
    }
}
