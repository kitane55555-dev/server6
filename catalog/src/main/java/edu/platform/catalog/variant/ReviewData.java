package edu.platform.catalog.variant;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("reviews")
public class ReviewData {

    @Id
    private Long id;

    private Long courseId;
    private Long userId;
    private Integer rating;
    private String body;

    public ReviewData() {
    }

    public Long getId() {
        return id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public Long getUserId() {
        return userId;
    }

    public Integer getRating() {
        return rating;
    }

    public String getBody() {
        return body;
    }
}