package exam_service.infrastructure.persistence;

import exam_service.domain.SessionStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Entity
@Table(
        name = "exam_sessions",
        uniqueConstraints = @UniqueConstraint(name = "uk_exam_student", columnNames = {"exam_id", "student_id"})
)
public class ExamSessionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false)
    private Long examId;

    @Column(name = "student_id", nullable = false)
    private long studentId;

    @Column(nullable = false)
    private Instant deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SessionStatus status;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "exam_session_answers", joinColumns = @JoinColumn(name = "session_id"))
    @MapKeyColumn(name = "question_id")
    @Column(name = "answer_value", nullable = false, length = 2000)
    private Map<Long, String> answers = new LinkedHashMap<>();

    protected ExamSessionEntity() {}

    public ExamSessionEntity(Long id, Long examId, long studentId, Instant deadline,
                             SessionStatus status, Map<Long, String> answers) {
        this.id = id;
        this.examId = examId;
        this.studentId = studentId;
        this.deadline = deadline;
        this.status = status;
        this.answers = new LinkedHashMap<>(answers);
    }

    public Long getId() { return id; }
    public Long getExamId() { return examId; }
    public long getStudentId() { return studentId; }
    public Instant getDeadline() { return deadline; }
    public SessionStatus getStatus() { return status; }
    public Map<Long, String> getAnswers() { return answers; }
    public void setDeadline(Instant deadline) {
        this.deadline = deadline;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public void replaceAnswers(Map<Long, String> newAnswers) {
        this.answers.clear();
        if (newAnswers != null) {
            this.answers.putAll(newAnswers);
        }
    }
}