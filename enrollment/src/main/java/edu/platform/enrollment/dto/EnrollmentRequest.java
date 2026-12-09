package edu.platform.enrollment.dto;

public record EnrollmentRequest(
        Long courseId,
        Long userId
) {
}