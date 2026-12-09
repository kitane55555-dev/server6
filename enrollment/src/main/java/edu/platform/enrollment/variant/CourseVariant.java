package edu.platform.enrollment.variant;

import java.util.List;

public record CourseVariant(
        Long courseId,
        String variantName,
        String description,
        Double averageRating,
        List<ReviewData> reviews
) {

    public record ReviewData(
            Long id,
            Long courseId,
            Long userId,
            Integer rating,
            String body
    ) {
    }
}