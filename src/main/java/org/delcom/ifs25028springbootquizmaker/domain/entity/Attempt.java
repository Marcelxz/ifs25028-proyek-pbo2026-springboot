package org.delcom.ifs25028springbootquizmaker.domain.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Attempt {
    private Integer id;
    private final Integer quizId;
    private final LocalDateTime startedAt;
    private LocalDateTime finishedAt; // null selama belum selesai
    private double score;             // persen, 0 sampai 100
    private List<AttemptAnswer> answers = new ArrayList<>();

    public Attempt(Integer id, Integer quizId, LocalDateTime startedAt,
                   LocalDateTime finishedAt, double score) {
        this.id = id;
        this.quizId = quizId;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.score = score;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getQuizId() { return quizId; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(LocalDateTime finishedAt) { this.finishedAt = finishedAt; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public List<AttemptAnswer> getAnswers() { return answers; }
    public void setAnswers(List<AttemptAnswer> answers) { this.answers = answers; }
}