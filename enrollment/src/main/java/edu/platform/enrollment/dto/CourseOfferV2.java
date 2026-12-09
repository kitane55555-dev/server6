package edu.platform.enrollment.dto;

import java.math.BigDecimal;

public record CourseOfferV2(
        Long courseId,
        String title,
        String description,
        String summary,
        BigDecimal price,
        Double rating,
        Boolean ratingAvailable
) {
}