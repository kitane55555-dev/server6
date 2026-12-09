package edu.platform.platform.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional
    public Course createCourse(Course course) {
        synchronizeDescriptionAndSummary(course);
        return courseRepository.save(course);
    }

    @Transactional(readOnly = true)
    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public Course getCourseWithTransaction(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    @Transactional
    public Course updateCourse(Long id, String title, String description) {
        Course course = courseRepository.findByIdWithLock(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        course.setTitle(title);
        course.setDescription(description);
        course.setSummary(description);

        return courseRepository.save(course);
    }

    private void synchronizeDescriptionAndSummary(Course course) {
        String value = course.getSummary();

        if (value == null || value.isBlank()) {
            value = course.getDescription();
        }

        course.setDescription(value);
        course.setSummary(value);
    }
}