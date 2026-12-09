package org.delcom.ifs25028springbootquizmaker.domain.entity;

import java.util.ArrayList;
import java.util.List;

public class Question {
    private Integer id;
    private Integer quizId;
    private String text;
    private QuestionType type;
    private String explanation;
    private Difficulty difficulty;
    private String sourceReference; // boleh null, contoh "Slide 12"
    private List<AnswerOption> options = new ArrayList<>();

    public Question(Integer id, Integer quizId, String text, QuestionType type,
                    String explanation, Difficulty difficulty, String sourceReference) {
        this.id = id;
        this.quizId = quizId;
        this.text = text;
        this.type = type;
        this.explanation = explanation;
        this.difficulty = difficulty;
        this.sourceReference = sourceReference;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getQuizId() { return quizId; }
    public void setQuizId(Integer quizId) { this.quizId = quizId; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public QuestionType getType() { return type; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Difficulty getDifficulty() { return difficulty; }
    public String getSourceReference() { return sourceReference; }
    public List<AnswerOption> getOptions() { return options; }
    public void setOptions(List<AnswerOption> options) { this.options = options; }

    /** Opsi yang benar, atau null jika belum ada. */
    public AnswerOption getCorrectOption() {
        for (AnswerOption option : options) {
            if (option.isCorrect()) {
                return option;
            }
        }
        return null;
    }
}