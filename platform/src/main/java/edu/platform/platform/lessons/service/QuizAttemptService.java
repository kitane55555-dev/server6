package edu.platform.platform.lessons.service;

import edu.platform.platform.lessons.Question;
import edu.platform.platform.lessons.QuizAttempt;
import edu.platform.platform.lessons.dto.AnswerRequest;
import edu.platform.platform.lessons.dto.QuizAttemptRequest;
import edu.platform.platform.lessons.repository.QuestionRepository;
import edu.platform.platform.lessons.repository.QuizAttemptRepository;
import edu.platform.platform.lessons.repository.QuizRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuizAttemptService {

    private final QuizAttemptRepository attemptRepository;
    private final QuestionRepository questionRepository;
    private final QuizRepository quizRepository;

    public QuizAttemptService(
            QuizAttemptRepository attemptRepository,
            QuestionRepository questionRepository,
            QuizRepository quizRepository) {

        this.attemptRepository = attemptRepository;
        this.questionRepository = questionRepository;
        this.quizRepository = quizRepository;
    }

    @Transactional
    public QuizAttempt completeQuiz(
            Long quizId,
            String studentEmail,
            QuizAttemptRequest request) {

        quizRepository.findById(quizId)
                .orElseThrow(() ->
                        new RuntimeException("Quiz not found"));

        if (request == null
                || request.getAnswers() == null
                || request.getAnswers().isEmpty()) {
            throw new RuntimeException("Answers must not be empty");
        }

        List<Question> questions =
                questionRepository.findByQuizId(quizId);

        int score = 0;

        for (AnswerRequest answer : request.getAnswers()) {

            if (answer.getQuestionId() == null) {
                throw new RuntimeException("Question ID is required");
            }

            Question question = questions.stream()
                    .filter(q -> q.getId().equals(answer.getQuestionId()))
                    .findFirst()
                    .orElseThrow(() ->
                            new RuntimeException(
                                    "Question does not belong to this quiz"));

            if (answer.getAnswer() != null
                    && question.getCorrectAnswer()
                            .equalsIgnoreCase(answer.getAnswer().trim())) {
                score++;
            }
        }

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuizId(quizId);
        attempt.setStudentEmail(studentEmail);
        attempt.setScore(score);

        return attemptRepository.save(attempt);
    }
}