package edu.platform.catalog.repository;

import edu.platform.catalog.Course;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface CourseRepository extends ReactiveCrudRepository<Course, Long> {
}