package edu.platform.platform.lessons.dto;

import jakarta.validation.constraints.NotBlank;

public class AnswerRequest {

    private Long questionId;

    @NotBlank
    private String answer;


    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }


    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }
}
