package edu.platform.platform.lessons.repository;

import edu.platform.platform.lessons.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

}
