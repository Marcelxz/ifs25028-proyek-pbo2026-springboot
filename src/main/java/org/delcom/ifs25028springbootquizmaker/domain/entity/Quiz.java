package org.delcom.ifs25028springbootquizmaker.domain.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Quiz {
    private Integer id;
    private final Integer userId;
    private String title;
    private String description;
    private String category;
    private Difficulty difficulty;
    private Integer durationMinutes; // boleh null = tanpa timer
    private String coverPath;        // boleh null
    private final QuizSource source;
    private final LocalDateTime createdAt;
    private List<Question> questions = new ArrayList<>();

    public Quiz(Integer id, Integer userId, String title, String description, String category,
                Difficulty difficulty, Integer durationMinutes, String coverPath,
                QuizSource source, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.difficulty = difficulty;
        this.durationMinutes = durationMinutes;
        this.coverPath = coverPath;
        this.source = source;
        this.createdAt = createdAt;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public String getCoverPath() { return coverPath; }
    public void setCoverPath(String coverPath) { this.coverPath = coverPath; }
    public QuizSource getSource() { return source; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }
}