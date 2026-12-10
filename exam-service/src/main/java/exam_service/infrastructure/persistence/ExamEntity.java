package exam_service.infrastructure.persistence;

import exam_service.domain.ExamStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exams")
public class ExamEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time", nullable = false)
    private Instant endTime;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "exam_questions", joinColumns = @JoinColumn(name = "exam_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "question_id", nullable = false)
    private List<Long> questionIds = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ExamStatus status;

    protected ExamEntity() {}

    public ExamEntity(Long id, String title, Instant startTime, Instant endTime,
                      int durationMinutes, List<Long> questionIds, ExamStatus status) {
        this.id = id;
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationMinutes = durationMinutes;
        this.questionIds = new ArrayList<>(questionIds);
        this.status = status;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public int getDurationMinutes() { return durationMinutes; }
    public List<Long> getQuestionIds() { return questionIds; }
    public ExamStatus getStatus() { return status; }
}