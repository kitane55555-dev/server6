package edu.platform.catalog;

import java.math.BigDecimal;

public record CourseOffer(
        Long courseId,
        String title,
        String description,
        String summary,
        BigDecimal price
) {
}