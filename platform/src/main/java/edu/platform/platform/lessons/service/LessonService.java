package edu.platform.platform.lessons.service;

import edu.platform.platform.catalog.Course;
import edu.platform.platform.catalog.CourseRepository;
import edu.platform.platform.lessons.Lesson;
import edu.platform.platform.lessons.LessonAccessDeniedException;
import edu.platform.platform.lessons.LessonNotFoundException;
import edu.platform.platform.lessons.LessonVersionConflictException;
import edu.platform.platform.lessons.dto.CourseWithLessonsResponse;
import edu.platform.platform.lessons.dto.LessonRequest;
import edu.platform.platform.lessons.dto.LessonResponse;
import edu.platform.platform.lessons.repository.LessonRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class LessonService {

    private final LessonRepository lessonRepository;
    private final CourseRepository courseRepository;

    public LessonService(
            LessonRepository lessonRepository,
            CourseRepository courseRepository) {
        this.lessonRepository = lessonRepository;
        this.courseRepository = courseRepository;
    }

    @Transactional
    public Lesson createLesson(
            LessonRequest request,
            Long userId,
            String role) {

        Course course = getCourseOrThrow(request.getCourseId());
        checkCourseAccess(course, userId, role);

        Lesson lesson = new Lesson();
        lesson.setCourseId(course.getId());
        lesson.setTitle(request.getTitle());
        lesson.setContent(request.getContent());

        return lessonRepository.save(lesson);
    }

    @Transactional(readOnly = true)
    public List<Lesson> getLessonsByCourse(Long courseId) {
        getCourseOrThrow(courseId);
        return lessonRepository.findByCourseId(courseId);
    }

    @Transactional(readOnly = true)
    public List<CourseWithLessonsResponse> getAllCoursesWithLessonsNPlusOne() {

        List<Course> courses = courseRepository.findAll();
        List<CourseWithLessonsResponse> result = new ArrayList<>();

        for (Course course : courses) {

            List<Lesson> courseLessons =
                    lessonRepository.findByCourseId(course.getId());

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

    @Transactional
    public Lesson updateLesson(
            Long lessonId,
            LessonRequest request,
            Long userId,
            String role) {

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() ->
                        new LessonNotFoundException("Lesson not found"));

        Course course = getCourseOrThrow(lesson.getCourseId());
        checkCourseAccess(course, userId, role);

        if (request.getVersion() == null
                || !request.getVersion().equals(lesson.getVersion())) {
            throw new LessonVersionConflictException(
                    "Lesson version conflict. Reload the lesson before updating");
        }

        if (request.getCourseId() == null
                || !request.getCourseId().equals(lesson.getCourseId())) {
            throw new LessonVersionConflictException(
                    "Moving a lesson to another course is not supported");
        }

        lesson.setTitle(request.getTitle());
        lesson.setContent(request.getContent());

        return lessonRepository.saveAndFlush(lesson);
    }

    private Course getCourseOrThrow(Long courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() ->
                        new LessonNotFoundException("Course not found"));
    }

    private void checkCourseAccess(
            Course course,
            Long userId,
            String role) {

        if (role != null && role.equalsIgnoreCase("ADMIN")) {
            return;
        }

        if (userId == null
                || !userId.equals(course.getTeacherId())) {
            throw new LessonAccessDeniedException(
                    "Only the course teacher or administrator can modify lessons");
        }
    }
}