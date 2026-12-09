package edu.platform.platform.reviews.dto;

public class ReviewResponse {

    private Long id;
    private Long courseId;
    private Long userId;
    private Integer rating;
    private String body;

    public ReviewResponse() {
    }

    public ReviewResponse(Long id, Long courseId, Long userId,
                          Integer rating, String body) {
        this.id = id;
        this.courseId = courseId;
        this.userId = userId;
        this.rating = rating;
        this.body = body;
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
