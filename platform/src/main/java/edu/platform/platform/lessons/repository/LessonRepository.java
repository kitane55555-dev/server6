package edu.platform.platform.lessons.repository;

import edu.platform.platform.lessons.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LessonRepository extends JpaRepository<Lesson, Long> {

    List<Lesson> findByCourseId(Long courseId);

    @Query("""
            SELECT l
            FROM Lesson l
            WHERE l.courseId IN :courseIds
            ORDER BY l.courseId, l.id
            """)
    List<Lesson> findByCourseIds(
            @Param("courseIds") List<Long> courseIds);
}