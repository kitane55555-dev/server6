package edu.platform.platform.lessons.service;

import edu.platform.platform.lessons.dto.QuestionRequest;
import edu.platform.platform.lessons.Question;
import edu.platform.platform.lessons.repository.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;

    public QuestionService(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Transactional
    public Question createQuestion(Long quizId, QuestionRequest request) {

        Question question = new Question();

        question.setQuizId(quizId);
        question.setText(request.getText());
        question.setCorrectAnswer(request.getCorrectAnswer());

        return questionRepository.save(question);
    }

    @Transactional(readOnly = true)
    public List<Question> getQuestionsByQuiz(Long quizId) {

        return questionRepository.findByQuizId(quizId);
    }
}
