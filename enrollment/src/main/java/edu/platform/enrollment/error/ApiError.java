package edu.platform.enrollment.error;

public record ApiError(
        String code,
        String message
) {
}