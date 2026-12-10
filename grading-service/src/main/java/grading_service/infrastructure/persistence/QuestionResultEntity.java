package grading_service.infrastructure.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "grading_question_results")
public class QuestionResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "result_id", nullable = false)
    private GradingResultEntity result;

    @Column(name = "question_id", nullable = false)
    private long questionId;

    @Column(name = "earned_points", nullable = false)
    private double earnedPoints;

    @Column(name = "max_points", nullable = false)
    private double maxPoints;

    protected QuestionResultEntity() {}

    public QuestionResultEntity(long questionId, double earnedPoints, double maxPoints) {
        this.questionId = questionId;
        this.earnedPoints = earnedPoints;
        this.maxPoints = maxPoints;
    }

    void setResult(GradingResultEntity result) { this.result = result; }

    public Long getId() { return id; }
    public GradingResultEntity getResult() { return result; }
    public long getQuestionId() { return questionId; }
    public double getEarnedPoints() { return earnedPoints; }
    public double getMaxPoints() { return maxPoints; }
}