package edu.platform.catalog.variant;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("course_variants")
public class CourseVariant {

    @Id
    private Long id;

    private Long courseId;

    private String variantName;

    private String description;

    public CourseVariant() {
    }

    public CourseVariant(
            Long id,
            Long courseId,
            String variantName,
            String description) {

        this.id = id;
        this.courseId = courseId;
        this.variantName = variantName;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getVariantName() {
        return variantName;
    }

    public void setVariantName(String variantName) {
        this.variantName = variantName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}