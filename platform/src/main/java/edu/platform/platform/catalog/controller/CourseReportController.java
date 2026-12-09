package edu.platform.platform.catalog.controller;

import edu.platform.platform.catalog.CourseReportProjection;
import edu.platform.platform.catalog.repository.CourseReportRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class CourseReportController {

    private final CourseReportRepository courseReportRepository;

    public CourseReportController(CourseReportRepository courseReportRepository) {
        this.courseReportRepository = courseReportRepository;
    }

    @GetMapping("/courses")
    public List<CourseReportProjection> getCourseReport() {
        return courseReportRepository.getCourseReport();
    }
}
