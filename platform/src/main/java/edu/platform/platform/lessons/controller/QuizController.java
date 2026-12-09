package edu.platform.platform.lessons.controller;

import edu.platform.platform.lessons.dto.QuestionRequest;
import edu.platform.platform.lessons.dto.QuizAttemptRequest;
import edu.platform.platform.lessons.dto.QuizRequest;
import edu.platform.platform.lessons.Question;
import edu.platform.platform.lessons.Quiz;
import edu.platform.platform.lessons.QuizAttempt;
import edu.platform.platform.lessons.service.QuestionService;
import edu.platform.platform.lessons.service.QuizAttemptService;
import edu.platform.platform.lessons.service.QuizService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class QuizController {


    private final QuizService quizService;
    private final QuestionService questionService;
    private final QuizAttemptService quizAttemptService;


    public QuizController(
            QuizService quizService,
            QuestionService questionService,
            QuizAttemptService quizAttemptService) {

        this.quizService = quizService;
        this.questionService = questionService;
        this.quizAttemptService = quizAttemptService;
    }


    // СЃРѕР·РґР°РЅРёРµ С‚РµСЃС‚Р°
    @PostMapping("/courses/{courseId}/quizzes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Quiz createQuiz(
            @PathVariable Long courseId,
            @Valid @RequestBody QuizRequest request) {

        return quizService.createQuiz(courseId, request);
    }


    // РїСЂРѕСЃРјРѕС‚СЂ С‚РµСЃС‚РѕРІ
    @GetMapping("/courses/{courseId}/quizzes")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<Quiz> getQuizzes(
            @PathVariable Long courseId) {

        return quizService.getQuizzesByCourse(courseId);
    }


    // РґРѕР±Р°РІР»РµРЅРёРµ РІРѕРїСЂРѕСЃРѕРІ
    @PostMapping("/quizzes/{quizId}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Question createQuestion(
            @PathVariable Long quizId,
            @Valid @RequestBody QuestionRequest request) {

        return questionService.createQuestion(quizId, request);
    }


    // РїСЂРѕСЃРјРѕС‚СЂ РІРѕРїСЂРѕСЃРѕРІ
    @GetMapping("/quizzes/{quizId}/questions")
    @PreAuthorize("hasAnyRole('STUDENT','TEACHER','ADMIN')")
    public List<Question> getQuestions(
            @PathVariable Long quizId) {

        return questionService.getQuestionsByQuiz(quizId);
    }


    // РїСЂРѕС…РѕР¶РґРµРЅРёРµ С‚РµСЃС‚Р°
    @PostMapping("/quizzes/{quizId}/attempt")
    @PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
    public QuizAttempt completeQuiz(
            @PathVariable Long quizId,
            @Valid @RequestBody QuizAttemptRequest request,
            Authentication authentication) {

        return quizAttemptService.completeQuiz(
                quizId,
                authentication.getName(),
                request
        );
    }
}
