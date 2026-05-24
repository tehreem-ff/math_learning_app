package com.mathapp.model;

import java.time.LocalDateTime;


public class Question {


    public enum QuestionType {
        MCQ,    // multiple choice
        INPUT   // free-text or numeric input
    }


    private int          questionId;
    private int          topicId;
    private int          difficulty;        // 1–5
    private QuestionType questionType;
    private String       questionText;      // raw LaTeX string
    private String       optionA;           // MCQ only
    private String       optionB;
    private String       optionC;
    private String       optionD;
    private String       correctAnswer;     // "A"/"B"/"C"/"D" or exact value
    private String       explanation;       // AI-generated explanation
    private LocalDateTime createdAt;


    public Question() {}

    // full constructor: use when loading a complete MCQ from the DB

    public Question(int          questionId,
                    int          topicId,
                    int          difficulty,
                    QuestionType questionType,
                    String       questionText,
                    String       optionA,
                    String       optionB,
                    String       optionC,
                    String       optionD,
                    String       correctAnswer,
                    String       explanation,
                    LocalDateTime createdAt) {

        this.questionId    = questionId;
        this.topicId       = topicId;
        this.difficulty    = difficulty;
        this.questionType  = questionType;
        this.questionText  = questionText;
        this.optionA       = optionA;
        this.optionB       = optionB;
        this.optionC       = optionC;
        this.optionD       = optionD;
        this.correctAnswer = correctAnswer;
        this.explanation   = explanation;
        this.createdAt     = createdAt;
    }

    // minimal constructor for INPUT-type questions (no option)
    public Question(int          topicId,
                    int          difficulty,
                    QuestionType questionType,
                    String       questionText,
                    String       correctAnswer,
                    String       explanation) {

        this.topicId       = topicId;
        this.difficulty    = difficulty;
        this.questionType  = questionType;
        this.questionText  = questionText;
        this.correctAnswer = correctAnswer;
        this.explanation   = explanation;
    }

    // domain helpers

    public boolean isCorrect(String userAnswer) {
        if (userAnswer == null || correctAnswer == null) return false;
        return correctAnswer.trim().equalsIgnoreCase(userAnswer.trim());
    }

    public boolean isMCQ() {
        return QuestionType.MCQ.equals(questionType);
    }


    //getters and setters

    public int getQuestionId() {
        return questionId;
    }

    public void setQuestionId(int questionId) {
        this.questionId = questionId;
    }

    public int getTopicId() {
        return topicId;
    }

    public void setTopicId(int topicId) {
        this.topicId = topicId;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(int difficulty) {
        if (difficulty < 1 || difficulty > 5) {
            throw new IllegalArgumentException("Difficulty must be between 1 and 5.");
        }
        this.difficulty = difficulty;
    }

    public QuestionType getQuestionType() {
        return questionType;
    }

    public void setQuestionType(QuestionType questionType) {
        this.questionType = questionType;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // utility

    @Override
    public String toString() {
        return "Question{" +
                "questionId="   + questionId   +
                ", topicId="    + topicId      +
                ", difficulty=" + difficulty   +
                ", type="       + questionType +
                ", text='"      + questionText + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Question)) return false;
        Question other = (Question) o;
        return questionId == other.questionId;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(questionId);
    }
}