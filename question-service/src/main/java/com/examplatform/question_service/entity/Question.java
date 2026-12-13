
package com.examplatform.question_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 3000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private QuestionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Difficulty difficulty;

    @Column(nullable = false)
    private Integer points;

    // Used for SHORT_ANSWER questions.
    // Never expose this field in student-facing responses.
    @Column(name = "expected_answer", length = 2000)
    private String expectedAnswer;

    @Column(length = 100)
    private String tag;

    // Accepted error for numeric answers.
    private Double tolerance;

    @OneToMany(
            mappedBy = "question",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Option> options = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Question() {
    }

    public Question(
            String content,
            QuestionType type,
            Difficulty difficulty,
            Integer points,
            String expectedAnswer) {

        this.content = content;
        this.type = type;
        this.difficulty = difficulty;
        this.points = points;
        this.expectedAnswer = expectedAnswer;
    }

    public void addOption(Option option) {
        options.add(option);
        option.setQuestion(this);
    }

    public void clearOptions() {
        for (Option option : options) {
            option.setQuestion(null);
        }
        options.clear();
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getContent() {
        return content;
    }

    public QuestionType getType() {
        return type;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Integer getPoints() {
        return points;
    }

    public String getExpectedAnswer() {
        return expectedAnswer;
    }

    public List<Option> getOptions() {
        return options;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Double getTolerance() {
        return tolerance;
    }

    public void setTolerance(Double tolerance) {
        this.tolerance = tolerance;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setType(QuestionType type) {
        this.type = type;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public void setExpectedAnswer(String expectedAnswer) {
        this.expectedAnswer = expectedAnswer;
    }
}
