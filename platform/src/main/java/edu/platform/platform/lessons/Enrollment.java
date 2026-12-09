package edu.platform.platform.lessons;

import jakarta.persistence.*;

@Entity
@Table(
name = "enrollments",
uniqueConstraints = {
@UniqueConstraint(
name = "uk_enrollments_user_course",
columnNames = {"user_id", "course_id"}
)
}
)
public class Enrollment {
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Long id;

@Column(name = "user_id", nullable = false)
private Long userId;

@Column(name = "course_id", nullable = false)
private Long courseId;

@Enumerated(EnumType.STRING)
@Column(nullable = false, length = 20)
private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

public Long getId() {
    return id;
}

public void setId(Long id) {
    this.id = id;
}

public Long getUserId() {
    return userId;
}

public void setUserId(Long userId) {
    this.userId = userId;
}

public Long getCourseId() {
    return courseId;
}

public void setCourseId(Long courseId) {
    this.courseId = courseId;
}

public EnrollmentStatus getStatus() {
    return status;
}

public void setStatus(EnrollmentStatus status) {
    this.status = status;
}

}
