package edu.platform.platform.lessons.controller;

import edu.platform.platform.lessons.Lesson;
import edu.platform.platform.lessons.dto.CourseWithLessonsResponse;
import edu.platform.platform.lessons.dto.LessonRequest;
import edu.platform.platform.lessons.service.LessonService;
import edu.platform.platform.users.service.UserInfo;
import edu.platform.platform.users.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LessonController {

    private final LessonService lessonService;
    private final UserService userService;

    public LessonController(
            LessonService lessonService,
            UserService userService) {
        this.lessonService = lessonService;
        this.userService = userService;
    }

    @GetMapping("/lessons/course/{courseId}")
    public ResponseEntity<List<Lesson>> getLessonsByCourse(
            @PathVariable Long courseId) {

        return ResponseEntity.ok(
                lessonService.getLessonsByCourse(courseId)
        );
    }

    @GetMapping("/courses/with-lessons")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<CourseWithLessonsResponse> getAllCoursesWithLessons() {
        return lessonService.getAllCoursesWithLessonsNPlusOne();
    }

    @PostMapping("/lessons")
    public ResponseEntity<Lesson> createLesson(
            @Valid @RequestBody LessonRequest request,
            Authentication authentication) {

        UserInfo userInfo =
                userService.findUserInfoByEmail(authentication.getName());

        Lesson lesson = lessonService.createLesson(
                request,
                userInfo.id(),
                userInfo.role()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(lesson);
    }

    @PutMapping("/lessons/{lessonId}")
    public ResponseEntity<Lesson> updateLesson(
            @PathVariable Long lessonId,
            @Valid @RequestBody LessonRequest request,
            Authentication authentication) {

        UserInfo userInfo =
                userService.findUserInfoByEmail(authentication.getName());

        Lesson lesson = lessonService.updateLesson(
                lessonId,
                request,
                userInfo.id(),
                userInfo.role()
        );

        return ResponseEntity.ok(lesson);
    }
}