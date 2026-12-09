package edu.platform.platform.lessons.dto;

import jakarta.validation.constraints.NotBlank;

public class QuestionRequest {

    @NotBlank
    private String text;

    @NotBlank
    private String correctAnswer;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }
}
