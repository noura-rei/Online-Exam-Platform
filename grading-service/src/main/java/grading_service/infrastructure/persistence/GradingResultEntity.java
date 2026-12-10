package grading_service.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "grading_results",
        uniqueConstraints = @UniqueConstraint(name = "uk_grading_results_session_id", columnNames = "session_id")
)
public class GradingResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private long sessionId;

    @Column(name = "exam_id", nullable = false)
    private long examId;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Column(name = "total_score", nullable = false)
    private double totalScore;

    @Column(name = "max_score", nullable = false)
    private double maxScore;

    @Column(name = "graded_at", nullable = false)
    private Instant gradedAt;

    @OneToMany(mappedBy = "result", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("id ASC")
    private List<QuestionResultEntity> questionResults = new ArrayList<>();

    protected GradingResultEntity() {}

    public GradingResultEntity(Long id, long sessionId, long examId, long studentId,
                               double totalScore, double maxScore, Instant gradedAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.examId = examId;
        this.studentId = studentId;
        this.totalScore = totalScore;
        this.maxScore = maxScore;
        this.gradedAt = gradedAt;
    }

    public void addQuestionResult(QuestionResultEntity item) {
        item.setResult(this);
        this.questionResults.add(item);
    }

    public Long getId() { return id; }
    public long getSessionId() { return sessionId; }
    public long getExamId() { return examId; }
    public long getStudentId() { return studentId; }
    public double getTotalScore() { return totalScore; }
    public double getMaxScore() { return maxScore; }
    public Instant getGradedAt() { return gradedAt; }
    public List<QuestionResultEntity> getQuestionResults() { return questionResults; }
}