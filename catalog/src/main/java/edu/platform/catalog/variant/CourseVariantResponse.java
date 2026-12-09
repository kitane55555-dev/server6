package edu.platform.catalog.variant;

import java.util.List;

public record CourseVariantResponse(
        Long courseId,
        String variantName,
        String description,
        Double averageRating,
        List<ReviewData> reviews
) {
}