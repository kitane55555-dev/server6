package edu.platform.enrollment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaidEnrollmentResponse(
        UUID sagaId,
        Long enrollmentId,
        Long courseId,
        Long userId,
        BigDecimal amount,
        String state
) {
}
