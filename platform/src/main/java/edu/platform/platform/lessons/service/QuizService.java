package edu.platform.platform.lessons.service;

import edu.platform.platform.lessons.dto.QuizRequest;
import edu.platform.platform.lessons.Quiz;
import edu.platform.platform.lessons.repository.QuizRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuizService {

    private final QuizRepository quizRepository;

    public QuizService(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    @Transactional
    public Quiz createQuiz(Long courseId, QuizRequest request) {

        Quiz quiz = new Quiz();

        quiz.setTitle(request.getTitle());
        quiz.setCourseId(courseId);

        return quizRepository.save(quiz);
    }

    @Transactional(readOnly = true)
    public List<Quiz> getQuizzesByCourse(Long courseId) {

        return quizRepository.findAll()
                .stream()
                .filter(q -> q.getCourseId().equals(courseId))
                .toList();
    }
}
