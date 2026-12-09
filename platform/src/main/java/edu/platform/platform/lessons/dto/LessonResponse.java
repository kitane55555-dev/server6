package edu.platform.platform.lessons.dto;

public class LessonResponse {

    private Long id;
    private Long courseId;
    private String title;
    private String content;
    private Long version;

    public LessonResponse(Long id, Long courseId, String title,
                          String content, Long version) {
        this.id = id;
        this.courseId = courseId;
        this.title = title;
        this.content = content;
        this.version = version;
    }

    public Long getId() {
        return id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Long getVersion() {
        return version;
    }
}
