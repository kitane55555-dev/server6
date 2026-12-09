package edu.platform.enrollment.dto;

import java.util.UUID;

public record EnrollmentResponse(
        Long id,
        Long courseId,
        Long userId,
        UUID eventId
) {
}