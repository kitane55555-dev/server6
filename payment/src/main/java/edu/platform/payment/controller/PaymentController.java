package edu.platform.payment.controller;

import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final DatabaseClient databaseClient;

    public PaymentController(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    @PostMapping("/refund")
    public Mono<Map<String, Object>> refund(
            @RequestParam UUID refundCommandId,
            @RequestParam UUID sagaId) {

        return databaseClient.sql("""
                SELECT command_id, enrollment_id, amount
                FROM payment_commands
                WHERE saga_id = :sagaId
                ORDER BY id DESC
                LIMIT 1
                """)
                .bind("sagaId", sagaId)
                .map((row, metadata) -> new PaymentData(
                        row.get("command_id", UUID.class),
                        row.get("enrollment_id", Long.class),
                        row.get("amount", BigDecimal.class)
                ))
                .one()
                .flatMap(payment ->
                        databaseClient.sql("""
                                INSERT INTO payment_refunds (
                                    refund_command_id,
                                    original_command_id,
                                    saga_id,
                                    enrollment_id,
                                    amount,
                                    status
                                )
                                VALUES (
                                    :refundCommandId,
                                    :originalCommandId,
                                    :sagaId,
                                    :enrollmentId,
                                    :amount,
                                    'REFUNDED'
                                )
                                ON CONFLICT (refund_command_id) DO NOTHING
                                """)
                                .bind("refundCommandId", refundCommandId)
                                .bind("originalCommandId", payment.commandId())
                                .bind("sagaId", sagaId)
                                .bind("enrollmentId", payment.enrollmentId())
                                .bind("amount", payment.amount())
                                .fetch()
                                .rowsUpdated()
                                .thenReturn(Map.of(
                                        "refundCommandId", refundCommandId,
                                        "originalCommandId", payment.commandId(),
                                        "sagaId", sagaId,
                                        "enrollmentId", payment.enrollmentId(),
                                        "amount", payment.amount(),
                                        "status", "REFUNDED"
                                ))
                );
    }

    private record PaymentData(
            UUID commandId,
            Long enrollmentId,
            BigDecimal amount
    ) {
    }
}