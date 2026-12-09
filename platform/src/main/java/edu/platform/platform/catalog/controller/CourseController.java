
package edu.platform.platform.catalog.controller;

import edu.platform.platform.catalog.Course;
import edu.platform.platform.catalog.CourseService;
import edu.platform.platform.catalog.dto.CourseRequest;
import edu.platform.platform.catalog.dto.CourseResponse;
import edu.platform.platform.catalog.dto.CourseWithLessonsResponse;
import edu.platform.platform.users.User;
import edu.platform.platform.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService courseService;
    private final UserService userService;

    public CourseController(
            CourseService courseService,
            UserService userService) {
        this.courseService = courseService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public CourseResponse createCourse(
            @Valid @RequestBody CourseRequest request,
            Authentication authentication) {

        User currentUser = userService.findByEmail(authentication.getName());

        Course course = new Course();
        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        course.setSummary(request.getSummary());

        if ("TEACHER".equals(currentUser.getRole())) {
            course.setTeacherId(currentUser.getId());
        } else {
            course.setTeacherId(request.getTeacherId());
        }

        Course saved = courseService.createCourse(course);
        return toResponse(saved);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<CourseResponse> getAllCourses() {
        return courseService.getAllCourses()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/with-lessons")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<CourseWithLessonsResponse> getAllCoursesWithLessons() {
        return courseService.getAllCoursesWithLessonsNPlusOne();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public CourseResponse updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest request,
            Authentication authentication) {

        User currentUser = userService.findByEmail(authentication.getName());

        Course existingCourse = courseService.getCourseById(id);

        if ("TEACHER".equals(currentUser.getRole())
                && !currentUser.getId().equals(existingCourse.getTeacherId())) {
            throw new AccessDeniedException(
                    "Teachers can modify only their own courses"
            );
        }

        Course courseData = new Course();
        courseData.setDescription(request.getDescription());
        courseData.setSummary(request.getSummary());

        String description = courseData.getSummary();

        if (description == null || description.isBlank()) {
            description = courseData.getDescription();
        }

        Course updated = courseService.updateCourse(
                id,
                request.getTitle(),
                description
        );

        return toResponse(updated);
    }

    private CourseResponse toResponse(Course course) {
        CourseResponse response = new CourseResponse();

        response.setId(course.getId());
        response.setTitle(course.getTitle());

        String description = course.getSummary();

        if (description == null || description.isBlank()) {
            description = course.getDescription();
        }

        response.setDescription(description);
        response.setSummary(description);
        response.setTeacherId(course.getTeacherId());

        return response;
    }
}
