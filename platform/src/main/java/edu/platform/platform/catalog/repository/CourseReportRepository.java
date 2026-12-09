package edu.platform.platform.catalog.repository;

import edu.platform.platform.catalog.Course;
import edu.platform.platform.catalog.CourseReportProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CourseReportRepository extends JpaRepository<Course, Long> {

    @Query(value = """
            SELECT
                c.id AS "courseId",
                c.title AS "title",
                (
                    SELECT COUNT(e.id)
                    FROM enrollments e
                    WHERE e.course_id = c.id
                      AND e.status = 'ACTIVE'
                ) AS "activeCount",
                (
                    SELECT AVG(r.rating)
                    FROM reviews r
                    WHERE r.course_id = c.id
                ) AS "averageRating"
            FROM courses c
            ORDER BY c.id
            """, nativeQuery = true)
    List<CourseReportProjection> getCourseReport();
}