package org.delcom.ifs25028springbootquizmaker.domain.entity;

public class AttemptAnswer {
    private Integer id;
    private Integer attemptId;
    private final Integer questionId;
    private final Integer selectedOptionId; // null = tidak dijawab
    private final boolean correct;

    public AttemptAnswer(Integer id, Integer attemptId, Integer questionId,
                         Integer selectedOptionId, boolean correct) {
        this.id = id;
        this.attemptId = attemptId;
        this.questionId = questionId;
        this.selectedOptionId = selectedOptionId;
        this.correct = correct;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getAttemptId() { return attemptId; }
    public void setAttemptId(Integer attemptId) { this.attemptId = attemptId; }
    public Integer getQuestionId() { return questionId; }
    public Integer getSelectedOptionId() { return selectedOptionId; }
    public boolean isCorrect() { return correct; }
}