package org.delcom.ifs25028springbootquizmaker.domain.entity;

public class AnswerOption {
    private Integer id;
    private Integer questionId;
    private int position;
    private String text;
    private boolean correct;

    public AnswerOption(Integer id, Integer questionId, int position, String text, boolean correct) {
        this.id = id;
        this.questionId = questionId;
        this.position = position;
        this.text = text;
        this.correct = correct;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getQuestionId() { return questionId; }
    public void setQuestionId(Integer questionId) { this.questionId = questionId; }
    public int getPosition() { return position; }
    public String getText() { return text; }
    public boolean isCorrect() { return correct; }
}