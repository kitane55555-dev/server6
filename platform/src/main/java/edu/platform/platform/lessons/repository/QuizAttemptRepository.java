package edu.platform.platform.lessons.repository;

import edu.platform.platform.lessons.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findByStudentEmail(String studentEmail);

}
