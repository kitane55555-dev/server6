package edu.platform.enrollment.dto;

import java.math.BigDecimal;

public record PaidEnrollmentRequest(
        Long courseId,
        Long userId,
        BigDecimal amount,
        String mode
) {
}
