package edu.platform.platform.catalog;

import edu.platform.platform.catalog.dto.CourseWithLessonsResponse;
import edu.platform.platform.lessons.Lesson;
import edu.platform.platform.lessons.dto.LessonResponse;
import edu.platform.platform.lessons.repository.LessonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final LessonRepository lessonRepository;

    public CourseService(
            CourseRepository courseRepository,
            LessonRepository lessonRepository) {

        this.courseRepository = courseRepository;
        this.lessonRepository = lessonRepository;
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

    @Transactional(readOnly = true)
    public List<CourseWithLessonsResponse> getAllCoursesWithLessonsNPlusOne() {

        List<Course> courses = courseRepository.findAll();

        List<Long> courseIds = courses.stream()
                .map(Course::getId)
                .toList();

        List<Lesson> lessons = courseIds.isEmpty()
                ? List.of()
                : lessonRepository.findByCourseIds(courseIds);

        Map<Long, List<Lesson>> lessonsByCourseId =
                lessons.stream()
                        .collect(Collectors.groupingBy(
                                Lesson::getCourseId
                        ));

        List<CourseWithLessonsResponse> result = new ArrayList<>();

        for (Course course : courses) {

            CourseWithLessonsResponse response =
                    new CourseWithLessonsResponse();

            response.setId(course.getId());
            response.setTitle(course.getTitle());

            String description = course.getSummary();

            if (description == null || description.isBlank()) {
                description = course.getDescription();
            }

            response.setDescription(description);
            response.setSummary(description);
            response.setTeacherId(course.getTeacherId());

            List<Lesson> courseLessons =
                    lessonsByCourseId.getOrDefault(
                            course.getId(),
                            List.of()
                    );

            response.setLessons(
                    courseLessons.stream()
                            .map(lesson -> new LessonResponse(
                                    lesson.getId(),
                                    lesson.getCourseId(),
                                    lesson.getTitle(),
                                    lesson.getContent(),
                                    lesson.getVersion()
                            ))
                            .toList()
            );

            result.add(response);
        }

        return result;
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